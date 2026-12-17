const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_trader_123";
const BOB_UID = "bob_trader_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("Unauthenticated user cannot read or write wallets, positions, orders, or transactions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Rogue",
      cashBalance: 1000,
      totalDeposited: 1000,
      totalPayout: 0,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("positions").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("orders").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
});

test("Wallet lifecycle: create, deposit update, payout update, and cross-user/ghost field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Create Alice's wallet mirroring TradingRepository.ensureWalletInitialized
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Trader",
      cashBalance: 1000.0,
      totalDeposited: 1000.0,
      totalPayout: 0.0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Deposit partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cashBalance: 1500.0,
      totalDeposited: 1500.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Payout partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cashBalance: 1200.0,
      totalPayout: 300.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Save UPI ID & Payee Name
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      upiId: "alice.trade@okaxis",
      upiPayeeName: "Alice Trader",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Reject invalid short UPI ID
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      upiId: "ab",
      upiPayeeName: "Alice",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Save custom client APK download link
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      downloadLink: "https://example.com/deltaa-exchange.apk",
      updatedAt: new Date(Date.now() - 150),
    })
  );

  // Reject invalid short download link
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      downloadLink: "bad",
      updatedAt: new Date(Date.now() - 120),
    })
  );

  // Save KYC details
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      kycEmail: "alice@example.com",
      kycPhone: "+919876543210",
      kycAadhaarAttached: true,
      kycLivePhotoAttached: true,
      kycStatus: "SUBMITTED",
      updatedAt: new Date(Date.now() - 115),
    })
  );

  // Reject invalid KYC status and short phone
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      kycEmail: "alice@example.com",
      kycPhone: "123",
      kycAadhaarAttached: true,
      kycLivePhotoAttached: true,
      kycStatus: "HACKED",
      updatedAt: new Date(Date.now() - 110),
    })
  );

  // Reject negative cashBalance
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cashBalance: -10.0,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject shadow/ghost field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cashBalance: 2000.0,
      isVipAdmin: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cashBalance: 1300.0,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      cashBalance: 999999.0,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  // Top-level users list denied
  await assertFails(aliceDb.collection("users").get());
});

test("Positions: Kotlin create, average-in update, close terminal state lock, and @DocumentId rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Create OPEN position (no id field, no null closePrice)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("positions")
      .doc("pos_btc_1")
      .set({
        userId: ALICE_UID,
        symbol: "BTC/USDT",
        baseAsset: "BTC",
        side: "LONG",
        quantity: 0.05,
        entryPrice: 95000.0,
        leverage: 10,
        marginUsed: 475.0,
        status: "OPEN",
        realizedPnl: 0.0,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject redundant @DocumentId `id` field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("positions")
      .doc("pos_bad_id")
      .set({
        id: "pos_bad_id",
        userId: ALICE_UID,
        symbol: "BTC/USDT",
        baseAsset: "BTC",
        side: "LONG",
        quantity: 0.05,
        entryPrice: 95000.0,
        leverage: 10,
        marginUsed: 475.0,
        status: "OPEN",
        realizedPnl: 0.0,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Average-in update on OPEN position
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("positions")
      .doc("pos_btc_1")
      .update({
        quantity: 0.1,
        entryPrice: 95500.0,
        leverage: 10,
        marginUsed: 955.0,
        updatedAt: new Date(Date.now() - 2000),
      })
  );

  // Close position transition
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("positions")
      .doc("pos_btc_1")
      .update({
        status: "CLOSED",
        realizedPnl: 120.5,
        closePrice: 96705.0,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Terminal state lock: cannot update CLOSED position
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("positions")
      .doc("pos_btc_1")
      .update({
        status: "OPEN",
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Kotlin list query succeeds for owner, fails for Bob
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("positions")
      .orderBy("updatedAt", "desc")
      .get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("positions").get()
  );
});

test("Orders: market/limit create, limit fill/cancel transitions, and terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 8000);

  // Create OPEN LIMIT order
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("ord_limit_1")
      .set({
        userId: ALICE_UID,
        symbol: "ETH/USDT",
        side: "BUY",
        orderType: "LIMIT",
        quantity: 0.5,
        price: 3200.0,
        totalValue: 1600.0,
        leverage: 5,
        fee: 0.8,
        realizedPnl: 0.0,
        status: "OPEN",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Cancel OPEN order
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("ord_limit_1")
      .update({
        status: "CANCELLED",
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Terminal lock: cannot re-open or fill a CANCELLED order
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("ord_limit_1")
      .update({
        status: "FILLED",
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Kotlin query alignment
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .orderBy("createdAt", "desc")
      .limit(100)
      .get()
  );
});

test("Transactions: immutable ledger create succeeds; update and delete fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_dep_1")
      .set({
        userId: ALICE_UID,
        type: "DEPOSIT",
        amount: 500.0,
        method: "UPI Instant",
        destination: "trader@upi",
        referenceCode: "DLT-DEP-492011",
        status: "COMPLETED",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Ledger entries cannot be modified or deleted
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_dep_1")
      .update({ amount: 50000.0 })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_dep_1")
      .delete()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .orderBy("createdAt", "desc")
      .limit(100)
      .get()
  );
});

test("Admin payment config: Admin (verified email) can write; unverified/client cannot write; signed-in client can get", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const clientDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "client@example.com",
      email_verified: true,
    })
    .firestore();
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: "indrashtraa@gmail.com",
      email_verified: false,
    })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext("admin_uid_01", {
      email: "Indrashtraa@gmail.com",
      email_verified: true,
    })
    .firestore();

  const past = new Date(Date.now() - 2000);

  // Unauthenticated cannot read or write
  await assertFails(unauthDb.collection("app_config").doc("payment").get());
  await assertFails(
    unauthDb.collection("app_config").doc("payment").set({
      upiId: "rogue@upi",
      upiPayeeName: "Rogue",
      updatedAt: past,
    })
  );

  // Non-admin client cannot create or update Admin payment config
  await assertFails(
    clientDb.collection("app_config").doc("payment").set({
      upiId: "client@upi",
      upiPayeeName: "Client",
      updatedAt: past,
    })
  );

  // Unverified admin email spoof must be rejected
  await assertFails(
    spoofedAdminDb.collection("app_config").doc("payment").set({
      upiId: "spoof@upi",
      upiPayeeName: "Spoof",
      updatedAt: past,
    })
  );

  // Verified Admin can create payment config
  await assertSucceeds(
    adminDb.collection("app_config").doc("payment").set({
      upiId: "deltaa.admin@okaxis",
      upiPayeeName: "Deltaa Exchange Official",
      qrImageBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJ",
      updatedAt: past,
    })
  );

  // Signed-in client CAN read app_config/payment, but CANNOT list app_config or update payment
  await assertSucceeds(clientDb.collection("app_config").doc("payment").get());
  await assertFails(clientDb.collection("app_config").get());
  await assertFails(
    clientDb.collection("app_config").doc("payment").update({
      upiId: "hijack@upi",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin cannot inject ghost fields or write other doc IDs under app_config
  await assertFails(
    adminDb.collection("app_config").doc("other").set({
      upiId: "deltaa.admin@okaxis",
      upiPayeeName: "Deltaa",
      updatedAt: past,
    })
  );
  await assertFails(
    adminDb.collection("app_config").doc("payment").update({
      upiId: "deltaa.admin@okaxis",
      extraSecret: "hacked",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Admin valid update succeeds
  await assertSucceeds(
    adminDb.collection("app_config").doc("payment").update({
      upiId: "deltaa.pay@ybl",
      upiPayeeName: "Deltaa Desk",
      qrImageBase64: "",
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("Deposit requests & Admin wallet transfer: client starts at $0, submits request, Admin approves/credits", async () => {
  const clientDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "client@example.com",
      email_verified: true,
    })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, {
      email: "bob@example.com",
      email_verified: true,
    })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext("admin_uid_01", {
      email: "indrashtraa@gmail.com",
      email_verified: true,
    })
    .firestore();

  const past = new Date(Date.now() - 5000);

  // Client initializes wallet with $0.00 balance
  await assertSucceeds(
    clientDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Client One",
      cashBalance: 0.0,
      totalDeposited: 0.0,
      totalPayout: 0.0,
      kycEmail: "client@example.com",
      kycPhone: "+919876543210",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Non-admin cannot list all users or read Alice's wallet
  await assertFails(bobDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Client submits a PENDING deposit request
  await assertSucceeds(
    clientDb.collection("deposit_requests").doc("req_001").set({
      userId: ALICE_UID,
      clientName: "Client One",
      clientEmail: "client@example.com",
      clientPhone: "+919876543210",
      amount: 1000.0,
      method: "UPI QR Scan",
      destination: "deltaa.admin@okaxis",
      referenceCode: "UTR429018472910",
      status: "PENDING",
      creditedAmount: 0.0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Client cannot self-approve or spoof already APPROVED status
  await assertFails(
    clientDb.collection("deposit_requests").doc("req_001").update({
      status: "APPROVED",
      creditedAmount: 1000.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    clientDb.collection("deposit_requests").doc("req_bad").set({
      userId: ALICE_UID,
      clientName: "Client One",
      clientEmail: "client@example.com",
      clientPhone: "+919876543210",
      amount: 1000.0,
      method: "UPI QR Scan",
      destination: "deltaa.admin@okaxis",
      referenceCode: "UTR999999",
      status: "APPROVED",
      creditedAmount: 1000.0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Client CAN query their own deposit requests; unfiltered list fails for non-admin
  await assertSucceeds(
    clientDb.collection("deposit_requests").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(clientDb.collection("deposit_requests").get());
  await assertFails(bobDb.collection("deposit_requests").doc("req_001").get());

  // Admin CAN list users & deposit requests, approve request, credit Alice's wallet, and write ledger tx
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(adminDb.collection("deposit_requests").orderBy("createdAt", "desc").get());

  await assertSucceeds(
    adminDb.collection("deposit_requests").doc("req_001").update({
      status: "APPROVED",
      creditedAmount: 1000.0,
      updatedAt: new Date(Date.now() - 800),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      cashBalance: 1000.0,
      totalDeposited: 1000.0,
      updatedAt: new Date(Date.now() - 800),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_admin_1").set({
      userId: ALICE_UID,
      type: "DEPOSIT",
      amount: 1000.0,
      method: "Admin Transfer",
      destination: "UPI QR Scan",
      referenceCode: "UTR429018472910",
      status: "COMPLETED",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Admin management: delete payment config, reduce client balance, edit/clear client UPI & status, place/close client trade", async () => {
  const clientDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "client@example.com",
      email_verified: true,
    })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, {
      email: "bob@example.com",
      email_verified: true,
    })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext("admin_uid_01", {
      email: "indrashtraa@gmail.com",
      email_verified: true,
    })
    .firestore();

  const past = new Date(Date.now() - 5000);

  // Admin creates and deletes app_config/payment; non-admin cannot delete
  await assertSucceeds(
    adminDb.collection("app_config").doc("payment").set({
      upiId: "admin@okaxis",
      upiPayeeName: "Deltaa Admin",
      updatedAt: past,
    })
  );
  await assertFails(clientDb.collection("app_config").doc("payment").delete());
  await assertSucceeds(adminDb.collection("app_config").doc("payment").delete());

  // Initialize Alice wallet with UPI and $1000
  await assertSucceeds(
    clientDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Client One",
      cashBalance: 1000.0,
      totalDeposited: 1000.0,
      totalPayout: 0.0,
      upiId: "client@ybl",
      upiPayeeName: "Client One",
      kycEmail: "client@example.com",
      kycPhone: "+919876543210",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Admin reduces (debits) client wallet balance, sets client QR, and updates profile/status
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      cashBalance: 400.0,
      totalPayout: 600.0,
      displayName: "Client Updated",
      qrImageBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJ",
      kycStatus: "VERIFIED",
      accountStatus: "SUSPENDED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin clears ONLY client upiId & upiPayeeName while keeping qrImageBase64
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Client Updated",
      cashBalance: 400.0,
      totalDeposited: 1000.0,
      totalPayout: 600.0,
      qrImageBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJ",
      kycEmail: "client@example.com",
      kycPhone: "+919876543210",
      kycStatus: "VERIFIED",
      accountStatus: "SUSPENDED",
      createdAt: past,
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // Admin clears client qrImageBase64 too
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Client Updated",
      cashBalance: 400.0,
      totalDeposited: 1000.0,
      totalPayout: 600.0,
      kycEmail: "client@example.com",
      kycPhone: "+919876543210",
      kycStatus: "VERIFIED",
      accountStatus: "SUSPENDED",
      createdAt: past,
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Client cannot self-reactivate accountStatus
  await assertFails(
    clientDb.collection("users").doc(ALICE_UID).update({
      accountStatus: "ACTIVE",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin places a trade and opens/closes position on Alice's account
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).collection("orders").doc("adm_ord_1").set({
      userId: ALICE_UID,
      symbol: "BTC/USDT",
      side: "BUY",
      orderType: "MARKET",
      quantity: 0.01,
      price: 95000.0,
      totalValue: 950.0,
      leverage: 10,
      fee: 0.475,
      realizedPnl: 0.0,
      status: "FILLED",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).collection("positions").doc("adm_pos_1").set({
      userId: ALICE_UID,
      symbol: "BTC/USDT",
      baseAsset: "BTC",
      side: "LONG",
      quantity: 0.01,
      entryPrice: 95000.0,
      leverage: 10,
      marginUsed: 95.0,
      status: "OPEN",
      realizedPnl: 0.0,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).collection("positions").doc("adm_pos_1").update({
      status: "CLOSED",
      realizedPnl: 25.0,
      closePrice: 97500.0,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Bob still cannot read or write Alice's positions or orders
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("positions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("orders").get());
});

