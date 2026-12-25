const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_UID = "customer_1";
const VENDOR_UID = "vendor_1";
const PICKER_UID = "picker_1";
const UNAPPROVED_DRIVER_UID = "driver_pending";
const APPROVED_DRIVER_UID = "driver_ok";
const STRANGER_UID = "stranger_1";
const ADMIN_UID = "admin_1";
const ADMIN_EMAIL = "mmaharaj746@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast(ms = 1000) {
  return new Date(Date.now() - ms);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("products").get());
  await assertFails(unauth.collection("orders").get());
  await assertFails(unauth.collection("users").doc(CUSTOMER_UID).get());
  await assertFails(unauth.collection("config").doc("store").get());
});

test("Driver cannot self-approve; only Admin approves drivers", async () => {
  const driverDb = testEnv.authenticatedContext(UNAPPROVED_DRIVER_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const ts = nowPast(5000);

  await assertSucceeds(
    driverDb.collection("users").doc(UNAPPROVED_DRIVER_UID).set({
      userId: UNAPPROVED_DRIVER_UID,
      name: "Ravi Rider",
      email: "ravi@example.com",
      phone: "9876543210",
      role: "CUSTOMER",
      active: true,
      emailVerified: true,
      phoneSaved: true,
      driverApproved: false,
      driverStatus: "NONE",
      vehicleNumber: "",
      deliveryOnline: false,
      pickerOnline: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Driver can apply (status = PENDING)
  await assertSucceeds(
    driverDb.collection("users").doc(UNAPPROVED_DRIVER_UID).update({
      driverStatus: "PENDING",
      vehicleNumber: "KA-01-AB-1234",
      updatedAt: nowPast(1000),
    })
  );

  // Driver cannot self-approve!
  await assertFails(
    driverDb.collection("users").doc(UNAPPROVED_DRIVER_UID).update({
      driverApproved: true,
      driverStatus: "APPROVED",
      updatedAt: nowPast(800),
    })
  );

  // Admin approves driver
  await assertSucceeds(
    adminDb.collection("users").doc(UNAPPROVED_DRIVER_UID).update({
      driverApproved: true,
      driverStatus: "APPROVED",
      role: "DELIVERY",
      updatedAt: nowPast(500),
    })
  );
});

test("Full flow: Customer -> Online Picker scan/tick -> Admin-Approved Driver -> 10m Arrival -> OTP -> Payment -> Delivered", async () => {
  const customerDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const pickerDb = testEnv.authenticatedContext(PICKER_UID).firestore();
  const pendingDriverDb = testEnv.authenticatedContext(UNAPPROVED_DRIVER_UID).firestore();
  const approvedDriverDb = testEnv.authenticatedContext(APPROVED_DRIVER_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const ts = nowPast(8000);

  // Seed user docs for pending and approved drivers
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(UNAPPROVED_DRIVER_UID).set({
      userId: UNAPPROVED_DRIVER_UID,
      name: "Pending Driver",
      role: "CUSTOMER",
      active: true,
      driverApproved: false,
      driverStatus: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(PICKER_UID).set({
      userId: PICKER_UID,
      name: "Kiran Picker",
      role: "PICKER",
      active: true,
      pickerApproved: true,
      pickerStatus: "APPROVED",
      pickerShift: "Morning",
      pickerZone: "Indiranagar Hub",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(APPROVED_DRIVER_UID).set({
      userId: APPROVED_DRIVER_UID,
      name: "Authorized Driver",
      role: "DELIVERY",
      active: true,
      driverApproved: true,
      driverStatus: "APPROVED",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // 1. Customer places order
  await assertSucceeds(
    customerDb.collection("orders").doc("ord_full").set({
      orderNumber: "GGI-4821",
      customerId: CUSTOMER_UID,
      customerName: "Asha Rao",
      customerPhone: "9876543210",
      addressSummary: "Flat 4B, Indiranagar",
      areaName: "Indiranagar",
      pinX: 0.52,
      pinY: 0.44,
      destLat: 12.9784,
      destLng: 77.6408,
      driverLat: 0,
      driverLng: 0,
      driverDistanceMeters: -1,
      vendorIds: [VENDOR_UID],
      itemSummaries: ["1x Vine-Ripened Tomatoes • ₹34", "1x Farm Fresh Milk • ₹68"],
      pickedItems: [],
      pickerId: "",
      pickerName: "",
      totalItems: 2,
      subtotal: 102,
      deliveryFee: 15,
      totalAmount: 117,
      paymentMethod: "COD",
      collectedMethod: "",
      paymentCollected: false,
      otpVerified: false,
      arrivedAtDoor: false,
      driverMessage: "",
      status: "PLACED",
      deliveryPartnerId: "",
      deliveryPartnerName: "",
      deliveryCode: "4821",
      etaMinutes: 5,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // 2. Approved Online Picker queries incoming PLACED orders, ticks items, marks READY_FOR_PICKUP
  await assertSucceeds(
    pickerDb.collection("orders").where("status", "in", ["PLACED", "PICKING"]).get()
  );
  await assertSucceeds(
    pickerDb.collection("orders").doc("ord_full").update({
      status: "PICKING",
      pickerId: PICKER_UID,
      pickerName: "Kiran Picker",
      pickedItems: ["0"],
      etaMinutes: 4,
      updatedAt: nowPast(4000),
    })
  );
  await assertSucceeds(
    pickerDb.collection("orders").doc("ord_full").update({
      status: "READY_FOR_PICKUP",
      pickerId: PICKER_UID,
      pickerName: "Kiran Picker",
      pickedItems: ["0", "1"],
      etaMinutes: 3,
      updatedAt: nowPast(3000),
    })
  );

  // 3. Unapproved driver is BLOCKED from accepting order!
  await assertFails(
    pendingDriverDb.collection("orders").doc("ord_full").update({
      deliveryPartnerId: UNAPPROVED_DRIVER_UID,
      deliveryPartnerName: "Pending Driver",
      status: "OUT_FOR_DELIVERY",
      etaMinutes: 3,
      driverMessage: "On the way!",
      updatedAt: nowPast(2500),
    })
  );

  // 4. Admin-approved driver accepts order and streams live GPS coordinates
  await assertSucceeds(
    approvedDriverDb.collection("orders").doc("ord_full").update({
      deliveryPartnerId: APPROVED_DRIVER_UID,
      deliveryPartnerName: "Authorized Driver",
      status: "OUT_FOR_DELIVERY",
      etaMinutes: 3,
      driverMessage: "Picked up from dark store, navigating via Google Maps.",
      updatedAt: nowPast(2000),
    })
  );
  await assertSucceeds(
    approvedDriverDb.collection("orders").doc("ord_full").update({
      driverLat: 12.9765,
      driverLng: 77.6382,
      driverDistanceMeters: 352,
      driverLocUpdatedAt: nowPast(1800),
      updatedAt: nowPast(1800),
    })
  );

  // Stranger cannot read order after it is OUT_FOR_DELIVERY
  await assertFails(strangerDb.collection("orders").doc("ord_full").get());

  // 5. Driver arrives within 10m & messages customer
  await assertSucceeds(
    approvedDriverDb.collection("orders").doc("ord_full").update({
      status: "ARRIVED",
      arrivedAtDoor: true,
      etaMinutes: 0,
      driverMessage: "Van reached (~10 mtrs from your pin). Please share your 4-digit OTP!",
      updatedAt: nowPast(1500),
    })
  );

  // 6. Cannot mark DELIVERED without otpVerified & paymentCollected!
  await assertFails(
    approvedDriverDb.collection("orders").doc("ord_full").update({
      status: "DELIVERED",
      updatedAt: nowPast(1200),
    })
  );

  // 7. Complete delivery with OTP verified & CASH payment collected
  await assertSucceeds(
    approvedDriverDb.collection("orders").doc("ord_full").update({
      status: "DELIVERED",
      otpVerified: true,
      paymentCollected: true,
      collectedMethod: "CASH",
      driverMessage: "Delivered safely! Payment collected (CASH).",
      etaMinutes: 0,
      updatedAt: nowPast(800),
    })
  );

  // 8. Terminal lock: delivered order cannot be mutated by driver
  await assertFails(
    approvedDriverDb.collection("orders").doc("ord_full").update({
      status: "CANCELLED",
      updatedAt: nowPast(400),
    })
  );
});

test("Picker cannot self-approve & Support Tickets are private to owner + Admin", async () => {
  const userDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const ts = nowPast(5000);

  await assertSucceeds(
    userDb.collection("users").doc(CUSTOMER_UID).set({
      userId: CUSTOMER_UID,
      name: "Meena Customer",
      email: "meena@example.com",
      role: "CUSTOMER",
      active: true,
      pickerApproved: false,
      pickerStatus: "NONE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cannot self-approve as Picker
  await assertFails(
    userDb.collection("users").doc(CUSTOMER_UID).update({
      pickerApproved: true,
      pickerStatus: "APPROVED",
      updatedAt: nowPast(2000),
    })
  );

  // Can apply as Picker (PENDING)
  await assertSucceeds(
    userDb.collection("users").doc(CUSTOMER_UID).update({
      pickerStatus: "PENDING",
      pickerShift: "Morning",
      pickerZone: "Indiranagar Hub",
      updatedAt: nowPast(1800),
    })
  );

  // Admin approves Picker
  await assertSucceeds(
    adminDb.collection("users").doc(CUSTOMER_UID).update({
      pickerApproved: true,
      pickerStatus: "APPROVED",
      role: "PICKER",
      updatedAt: nowPast(1600),
    })
  );

  // Customer creates support ticket
  await assertSucceeds(
    userDb.collection("supportTickets").doc("tkt_1").set({
      ticketNumber: "SUP-1024",
      userId: CUSTOMER_UID,
      userName: "Meena Customer",
      userEmail: "meena@example.com",
      userPhone: "9876543210",
      category: "ORDER_ISSUE",
      orderNumber: "GGI-4821",
      subject: "Need fresh milk replacement",
      message: "Milk pouch seal looked loose.",
      status: "OPEN",
      adminReply: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Stranger cannot read or reply to customer's support ticket
  await assertFails(strangerDb.collection("supportTickets").doc("tkt_1").get());
  await assertFails(
    userDb.collection("supportTickets").doc("tkt_1").update({
      status: "RESOLVED",
      adminReply: "Fake reply",
      updatedAt: nowPast(1000),
    })
  );

  // Admin replies & resolves
  await assertSucceeds(
    adminDb.collection("supportTickets").doc("tkt_1").update({
      status: "RESOLVED",
      adminReply: "Replacement dispatched via next driver!",
      updatedAt: nowPast(500),
    })
  );
});

test("Turn 4: Post-delivery photo/claim, self-refund block, driver hold/inactive block, SOS & riderPresence", async () => {
  const customerDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const heldDriverDb = testEnv.authenticatedContext("driver_held").firestore();
  const inactiveDriverDb = testEnv.authenticatedContext("driver_inactive").firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const ts = nowPast(8000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc("driver_held").set({
      userId: "driver_held",
      name: "Held Driver",
      role: "DELIVERY",
      active: true,
      driverApproved: true,
      driverActive: false,
      driverHeld: true,
      driverMistakesToday: 2,
      driverPendingChargeRs: 180,
      driverStatus: "APPROVED",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc("driver_inactive").set({
      userId: "driver_inactive",
      name: "Inactive Driver",
      role: "DELIVERY",
      active: true,
      driverApproved: true,
      driverActive: false,
      driverHeld: false,
      driverStatus: "APPROVED",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("orders").doc("ord_delivered").set({
      orderNumber: "GGI-9001",
      customerId: CUSTOMER_UID,
      customerName: "Asha Rao",
      addressSummary: "Indiranagar",
      areaName: "Indiranagar",
      pinX: 0.5,
      pinY: 0.5,
      vendorIds: [VENDOR_UID],
      itemSummaries: ["1x Milk • ₹68"],
      totalItems: 1,
      subtotal: 68,
      deliveryFee: 15,
      totalAmount: 83,
      paymentMethod: "COD",
      collectedMethod: "CASH",
      paymentCollected: true,
      otpVerified: true,
      arrivedAtDoor: true,
      status: "DELIVERED",
      deliveryPartnerId: APPROVED_DRIVER_UID,
      deliveryPartnerName: "Authorized Driver",
      deliveryCode: "9001",
      etaMinutes: 0,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("orders").doc("ord_ready").set({
      orderNumber: "GGI-9002",
      customerId: CUSTOMER_UID,
      customerName: "Asha Rao",
      addressSummary: "Indiranagar",
      areaName: "Indiranagar",
      pinX: 0.5,
      pinY: 0.5,
      vendorIds: [VENDOR_UID],
      itemSummaries: ["1x Tomatoes • ₹34"],
      totalItems: 1,
      subtotal: 34,
      deliveryFee: 15,
      totalAmount: 49,
      paymentMethod: "COD",
      status: "READY_FOR_PICKUP",
      deliveryPartnerId: "",
      deliveryPartnerName: "",
      deliveryCode: "9002",
      etaMinutes: 3,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // 1. Customer uploads real delivery proof photo + OPEN complaint
  await assertSucceeds(
    customerDb.collection("orders").doc("ord_delivered").update({
      deliveryProofPhotoBase64: "abc123base64photo",
      issueType: "DAMAGED",
      issueItemName: "Milk",
      issueNotes: "Pouch leaked inside bag",
      issueStatus: "OPEN",
      updatedAt: nowPast(2000),
    })
  );

  // 2. Customer CANNOT self-issue refund or coupon!
  await assertFails(
    customerDb.collection("orders").doc("ord_delivered").update({
      refundAmount: 68,
      issueStatus: "REFUNDED",
      updatedAt: nowPast(1500),
    })
  );

  // 3. Admin resolves claim with refund & driver fault
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_delivered").update({
      issueStatus: "REFUNDED",
      refundAmount: 68,
      issueDriverFault: true,
      adminResolutionNote: "Refunded ₹68 to customer wallet",
      updatedAt: nowPast(1000),
    })
  );

  // 4. Held & Inactive drivers CANNOT accept READY_FOR_PICKUP orders
  await assertFails(
    heldDriverDb.collection("orders").doc("ord_ready").update({
      deliveryPartnerId: "driver_held",
      deliveryPartnerName: "Held Driver",
      status: "OUT_FOR_DELIVERY",
      etaMinutes: 3,
      driverMessage: "Trying while held",
      updatedAt: nowPast(1000),
    })
  );
  await assertFails(
    inactiveDriverDb.collection("orders").doc("ord_ready").update({
      deliveryPartnerId: "driver_inactive",
      deliveryPartnerName: "Inactive Driver",
      status: "OUT_FOR_DELIVERY",
      etaMinutes: 3,
      driverMessage: "Trying while inactive",
      updatedAt: nowPast(1000),
    })
  );

  // 5. SOS alert create (OPEN) + Admin assist update
  await assertSucceeds(
    heldDriverDb.collection("sosAlerts").doc("sos_1").set({
      alertNumber: "SOS-1001",
      driverId: "driver_held",
      driverName: "Held Driver",
      driverPhone: "9876543210",
      vehicleNumber: "KA-01-XX-9999",
      message: "Minor road accident near junction",
      lat: 12.9716,
      lng: 77.5946,
      status: "OPEN",
      adminNote: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    heldDriverDb.collection("sosAlerts").doc("sos_1").update({
      status: "RESOLVED",
      adminNote: "Self resolved",
      updatedAt: nowPast(800),
    })
  );
  await assertSucceeds(
    adminDb.collection("sosAlerts").doc("sos_1").update({
      status: "ASSISTED",
      adminNote: "Ambulance & nearby rider notified",
      updatedAt: nowPast(500),
    })
  );

  // 6. RiderPresence owner-only write
  await assertSucceeds(
    heldDriverDb.collection("riderPresence").doc("driver_held").set({
      driverId: "driver_held",
      driverName: "Held Driver",
      phone: "9876543210",
      vehicleNumber: "KA-01-XX-9999",
      online: true,
      lat: 12.97,
      lng: 77.60,
      updatedAt: ts,
    })
  );
  await assertFails(
    strangerDb.collection("riderPresence").doc("driver_held").set({
      driverId: "driver_held",
      driverName: "Spoof",
      online: false,
      updatedAt: ts,
    })
  );
});

test("Admin saves separate app download URLs in config/store; non-admin blocked", async () => {
  const customerDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const ts = nowPast(1000);
  const payload = {
    promoTitle: "Fresh in 5 Minutes",
    promoSubtitle: "Farm veggies, chilled milk & seasonal fruits",
    deliveryMinutes: 5,
    deliveryFee: 15,
    freeDeliveryAbove: 199,
    storeOpen: true,
    customerAppUrl: "https://play.google.com/store/apps/details?id=com.ggicart.customer",
    pickerAppUrl: "https://play.google.com/store/apps/details?id=com.ggicart.picker",
    driverAppUrl: "https://play.google.com/store/apps/details?id=com.ggicart.driver",
    partnerAppUrl: "",
    supportAppUrl: "",
    adminAppUrl: "",
    updatedAt: ts,
  };

  await assertFails(customerDb.collection("config").doc("store").set(payload));
  await assertSucceeds(adminDb.collection("config").doc("store").set(payload));
  await assertSucceeds(customerDb.collection("config").doc("store").get());
});


