import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { after, before, beforeEach, test } from 'node:test';
import {
  assertFails, assertSucceeds, initializeTestEnvironment,
} from '@firebase/rules-unit-testing';
import {
  collection, deleteDoc, doc, getDoc, getDocs, increment, runTransaction, serverTimestamp, setDoc, Timestamp,
  updateDoc, writeBatch,
} from 'firebase/firestore';

let env;
const alice = () => env.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }).firestore();
const bob = () => env.authenticatedContext('bob', { email: 'bob@example.com', email_verified: true }).firestore();
const unverified = () => env.authenticatedContext('alice', { email: 'alice@example.com', email_verified: false }).firestore();
const anonymous = () => env.unauthenticatedContext().firestore();

const ibuprofen = { name: 'Ibuprofen', price: 75, availableUnits: 200 };
const paracetamol = { name: 'Paracetamol', price: 50, availableUnits: 150 };
const pack = (medicine, quantity) => ({ ...medicine, quantity });
const quantitiesOf = (items) => Object.fromEntries(items.map((item) => [item.name, item.quantity]));
const order = (overrides = {}) => {
  const cartList = overrides.cartList ?? [pack(ibuprofen, 2), pack(paracetamol, 1)];
  return {
    cartList, quantities: quantitiesOf(cartList), address: '1 Test Street', dateTime: '2030-01-01 10:00',
    paymentMethod: 'Cash on Delivery', delivered: false, orderId: 'o1', createdAt: serverTimestamp(), ...overrides,
  };
};
// Order of a previous version of the app, which did not change the stock
const legacyOrder = (overrides = {}) => {
  const { quantities, createdAt, ...data } = order({ cartList: [ibuprofen, paracetamol], orderId: 'legacy', ...overrides });
  return data;
};
const unitsOf = async (db, name) => (await getDoc(doc(db, `MEDICINES/${name}`))).data().availableUnits;

// Places an order like the app does, see Orders.java. "stock" replaces the new units of single medicines.
const place = (db, data, { uid = 'alice', stock = {}, skip = [] } = {}) => runTransaction(db, async (transaction) => {
  const units = {};
  for (const { name } of data.cartList) {
    units[name] = (await transaction.get(doc(db, `MEDICINES/${name}`))).data()?.availableUnits;
  }
  for (const { name, quantity } of data.cartList) {
    if (!skip.includes(name)) {
      transaction.update(doc(db, `MEDICINES/${name}`), {
        availableUnits: stock[name] ?? units[name] - quantity, stockOrder: data.orderId, stockTime: serverTimestamp(),
      });
    }
    transaction.delete(doc(db, `USERS/${uid}/CART/${name}`));
  }
  transaction.set(doc(db, `USERS/${uid}/ORDERS/${data.orderId}`), data);
});

// Cancels medicines of an order like the app does. "stock" replaces the new units of single medicines.
const cancel = (db, orderId, names, { uid = 'alice', stock = {}, remaining } = {}) => runTransaction(db, async (transaction) => {
  const reference = doc(db, `USERS/${uid}/ORDERS/${orderId}`);
  const { cartList } = (await transaction.get(reference)).data();
  const units = {};
  for (const name of names) {
    units[name] = (await transaction.get(doc(db, `MEDICINES/${name}`))).data().availableUnits;
  }
  const left = remaining ?? cartList.filter((item) => !names.includes(item.name));
  if (left.length === 0) {
    transaction.delete(reference);
  } else {
    transaction.update(reference, { cartList: left, quantities: quantitiesOf(left) });
  }
  for (const name of names) {
    const { quantity } = cartList.find((item) => item.name === name) ?? { quantity: 1 };
    transaction.update(doc(db, `MEDICINES/${name}`), {
      availableUnits: stock[name] ?? units[name] + quantity, stockOrder: '', stockReturn: orderId, stockTime: serverTimestamp(),
    });
  }
});
const appointment = (overrides = {}) => ({
  labName: 'Lab', labAddress: 'Street', labPhoneNumber: '1', testName: 'Thyroid Profile', testImage: '',
  description: '', prerequisites: '', price: 600, date: '1/1/2030', time: '10:0',
  appointmentId: 'a1', labId: 'lab', packageId: 'thyroid', ...overrides,
});
const doctor = (overrides = {}) => ({
  DOC_NAME: 'D', DOC_SPECIALITY: 'S', DOC_ADDRESS: 'A', DOC_HOSPITAL: 'H',
  DOC_EMAIL: 'd@example.com', DOC_PHONE: '1', DOC_STATUS: true, ...overrides,
});

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-glucoguide',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8') },
  });
});
after(() => env.cleanup());

beforeEach(async () => {
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(doc(db, 'MEDICINES/Ibuprofen'), ibuprofen);
    await setDoc(doc(db, 'MEDICINES/Paracetamol'), paracetamol);
    await setDoc(doc(db, 'MEDICINES/SoldOut'), { name: 'SoldOut', price: 10, availableUnits: 0 });
    await setDoc(doc(db, 'USERS/bob/ORDERS/legacy'), legacyOrder());
    for (let i = 0; i < 11; i++) {
      await setDoc(doc(db, `MEDICINES/M${i}`), { name: `M${i}`, price: i + 1, availableUnits: 5 });
    }
    await setDoc(doc(db, 'LAB_TEST_DATA/lab'), { NAME: 'Lab' });
    await setDoc(doc(db, 'LAB_TEST_DATA/lab/LAB_INFO/thyroid'), { packageName: 'Thyroid Profile', price: 600 });
    await setDoc(doc(db, 'USERS/TOTAL_USERS'), { COUNT: 5 });
    await setDoc(doc(db, 'USERS/bob'), { EMAIL: 'bob@example.com', NAME: 'Bob' });
    await setDoc(doc(db, 'USERS/bob/DOCTOR/d'), doctor());
    await setDoc(doc(db, 'USERS/bob/ORDERS/o1'), order());
    await setDoc(doc(db, 'USERS/bob/ORDERS/done'), order({ orderId: 'done', delivered: true }));
    await setDoc(doc(db, 'USERS/bob/CART/Ibuprofen'), ibuprofen);
    await setDoc(doc(db, 'USERS/bob/Appointments/a1'), appointment());
  });
});

test('anonymous clients can read nothing', async () => {
  for (const path of ['USERS/bob', 'USERS/bob/ORDERS/o1', 'USERS/bob/DOCTOR/d', 'USERS/bob/Appointments/a1',
    'MEDICINES/Ibuprofen', 'LAB_TEST_DATA/lab', 'USERS/nobody', 'OTHER/x']) {
    await assertFails(getDoc(doc(anonymous(), path)));
  }
  await assertFails(setDoc(doc(anonymous(), 'USERS/x'), { EMAIL: 'x', NAME: 'x' }));
});

test('users cannot read or change another account', async () => {
  for (const path of ['USERS/bob', 'USERS/bob/ORDERS/o1', 'USERS/bob/DOCTOR/d',
    'USERS/bob/CART/Ibuprofen', 'USERS/bob/Appointments/a1']) {
    await assertFails(getDoc(doc(alice(), path)));
    await assertFails(deleteDoc(doc(alice(), path)));
  }
  await assertFails(getDocs(collection(alice(), 'USERS')));
  await assertFails(setDoc(doc(alice(), 'USERS/bob/ORDERS/o2'), order({ orderId: 'o2' })));
});

test('owners can read their own data', async () => {
  for (const path of ['USERS/bob', 'USERS/bob/ORDERS/o1', 'USERS/bob/DOCTOR/d', 'USERS/bob/Appointments/a1']) {
    await assertSucceeds(getDoc(doc(bob(), path)));
  }
  await assertSucceeds(getDocs(collection(bob(), 'USERS/bob/ORDERS')));
});

test('sign-up creates a profile and increments the counter exactly once', async () => {
  const signUp = (db, count) => {
    const batch = writeBatch(db);
    batch.set(doc(db, 'USERS/alice'), { EMAIL: 'alice@example.com', NAME: 'Alice' });
    batch.update(doc(db, 'USERS/TOTAL_USERS'), { COUNT: increment(count) });
    return batch.commit();
  };
  await assertFails(signUp(unverified(), 100));
  await assertSucceeds(signUp(unverified(), 1));
  await assertFails(updateDoc(doc(alice(), 'USERS/TOTAL_USERS'), { COUNT: increment(1) }));
  await assertFails(getDoc(doc(alice(), 'USERS/TOTAL_USERS')));
});

test('profiles reject extra fields and foreign addresses', async () => {
  await assertFails(setDoc(doc(alice(), 'USERS/alice'), { EMAIL: 'alice@example.com', NAME: 'A', ROLE: 'admin' }));
  await assertFails(setDoc(doc(alice(), 'USERS/alice'), { EMAIL: 'bob@example.com', NAME: 'A' }));
});

test('unverified accounts cannot use subcollections', async () => {
  await assertFails(setDoc(doc(unverified(), 'USERS/alice/DOCTOR/d'), doctor()));
  await assertFails(setDoc(doc(unverified(), 'USERS/alice/ORDERS/o1'), order()));
});

test('the catalogue is read only', async () => {
  await assertSucceeds(getDocs(collection(alice(), 'MEDICINES')));
  await assertSucceeds(getDocs(collection(alice(), 'LAB_TEST_DATA/lab/LAB_INFO')));
  await assertFails(updateDoc(doc(alice(), 'MEDICINES/Ibuprofen'), { price: 1 }));
  await assertFails(updateDoc(doc(alice(), 'LAB_TEST_DATA/lab/LAB_INFO/thyroid'), { price: 1 }));
});

test('an order takes its units from the stock', async () => {
  await assertSucceeds(place(alice(), order()));
  assert.equal(await unitsOf(alice(), 'Ibuprofen'), 198);
  assert.equal(await unitsOf(alice(), 'Paracetamol'), 149);
  await assertSucceeds(place(alice(), order({ orderId: 'o2' })));
  assert.equal(await unitsOf(alice(), 'Ibuprofen'), 196);
});

test('an order without the matching change of the stock is rejected', async () => {
  await assertFails(setDoc(doc(alice(), 'USERS/alice/ORDERS/o1'), order()));
  await assertFails(place(alice(), order(), { skip: ['Paracetamol'] }));
  await assertFails(place(alice(), order(), { stock: { Ibuprofen: 200 } }));
  await assertFails(place(alice(), order(), { stock: { Ibuprofen: 0 } }));
  await assertFails(place(alice(), order(), { stock: { Ibuprofen: 500 } }));
  await assertFails(place(alice(), order({ quantities: { Ibuprofen: 1, Paracetamol: 1 } })));
  await assertFails(place(alice(), order({ quantities: { Ibuprofen: 2, Paracetamol: 1, M1: 1 } })));
  assert.equal(await unitsOf(alice(), 'Ibuprofen'), 200);
});

test('nobody can order more than there is or than ten packages', async () => {
  const { M1, M2 } = { M1: { name: 'M1', price: 2 }, M2: { name: 'M2', price: 3 } };
  await assertSucceeds(place(alice(), order({ cartList: [pack(M1, 5)] })));
  assert.equal(await unitsOf(alice(), 'M1'), 0);
  await assertFails(place(alice(), order({ orderId: 'o2', cartList: [pack(M1, 1)] })));
  await assertFails(place(alice(), order({ orderId: 'o2', cartList: [pack(M2, 6)] })));
  for (const quantity of [0, -5, 11, 1.5, '1']) {
    await assertFails(place(alice(), order({ orderId: 'o2', cartList: [pack(ibuprofen, quantity)] })));
  }
});

test('orders must use catalogue prices', async () => {
  const wrong = (cartList) => assertFails(place(alice(), order({ cartList })));
  await wrong([pack({ ...ibuprofen, price: 1 }, 1)]);
  await wrong([pack({ ...ibuprofen, price: -75 }, 1)]);
  await wrong([pack(ibuprofen, 1), pack({ ...paracetamol, price: 0 }, 1)]);
  await wrong([pack(ibuprofen, 1), pack(ibuprofen, 1)]);
  await wrong([pack({ name: 'SoldOut', price: 10 }, 1)]);
  await assertFails(setDoc(doc(alice(), 'USERS/alice/ORDERS/o1'), order({ cartList: [pack({ name: 'Unknown', price: 1 }, 1)] })));
  await assertFails(setDoc(doc(alice(), 'USERS/alice/ORDERS/o1'), order({ cartList: [] })));
});

test('orders allow ten medicines and reject eleven', async () => {
  const items = Array.from({ length: 11 }, (_, i) => pack({ name: `M${i}`, price: i + 1, availableUnits: 5 }, 1 + (i % 3)));
  const ten = items.slice(0, 10);
  await assertSucceeds(place(alice(), order({ cartList: ten })));
  await assertSucceeds(cancel(alice(), 'o1', ['M0']));
  await assertSucceeds(cancel(alice(), 'o1', ten.slice(1).map((item) => item.name)));
  for (const { name } of ten) {
    assert.equal(await unitsOf(alice(), name), 5);
  }
  await assertSucceeds(place(alice(), order({ orderId: 'o2', cartList: ten })));
  await assertSucceeds(cancel(alice(), 'o2', ten.map((item) => item.name)));
  await assertFails(place(alice(), order({ orderId: 'o3', cartList: items })));
  const lastWrong = ten.map((item, i) => (i === 9 ? { ...item, price: 0 } : item));
  await assertFails(place(alice(), order({ orderId: 'o4', cartList: lastWrong })));
});

test('orders cannot be created as delivered, with unknown fields or with another date', async () => {
  await assertFails(place(alice(), order({ delivered: true })));
  await assertFails(place(alice(), order({ paid: true })));
  await assertFails(place(alice(), order({ paymentMethod: 'Free' })));
  await assertFails(place(alice(), order({ address: '' })));
  await assertFails(place(alice(), order({ createdAt: Timestamp.fromMillis(0) })));
  await assertFails(place(alice(), order({ orderId: 'other' }), { uid: 'bob' }));
});

test('a cancelled order returns its units exactly once', async () => {
  await place(alice(), order());
  await assertFails(cancel(alice(), 'o1', ['Ibuprofen'], { stock: { Ibuprofen: 201 } }));
  await assertSucceeds(cancel(alice(), 'o1', ['Ibuprofen']));
  assert.equal(await unitsOf(alice(), 'Ibuprofen'), 200);
  // Already returned
  await assertFails(updateDoc(doc(alice(), 'MEDICINES/Ibuprofen'), {
    availableUnits: 202, stockOrder: '', stockReturn: 'o1', stockTime: serverTimestamp(),
  }));
  await assertFails(cancel(alice(), 'o1', ['Ibuprofen'], { remaining: [pack(paracetamol, 1)], stock: { Ibuprofen: 202 } }));
  await assertSucceeds(cancel(alice(), 'o1', ['Paracetamol']));
  assert.equal(await unitsOf(alice(), 'Paracetamol'), 150);
  await assertFails(updateDoc(doc(alice(), 'MEDICINES/Paracetamol'), {
    availableUnits: 151, stockOrder: '', stockReturn: 'o1', stockTime: serverTimestamp(),
  }));
});

test('the stock only changes together with an own order', async () => {
  const change = (db, data) => updateDoc(doc(db, 'MEDICINES/Ibuprofen'), { stockTime: serverTimestamp(), ...data });
  await assertFails(updateDoc(doc(alice(), 'MEDICINES/Ibuprofen'), { availableUnits: 0 }));
  await assertFails(change(alice(), { availableUnits: 0, stockOrder: 'none' }));
  await assertFails(change(alice(), { availableUnits: 202, stockOrder: '', stockReturn: 'o1' }));
  await assertFails(change(alice(), { availableUnits: 198, stockOrder: 'o1' }));
  // The order exists already, so its units have been taken
  await assertFails(change(bob(), { availableUnits: 198, stockOrder: 'o1' }));
  await assertFails(change(bob(), { availableUnits: 202, stockOrder: '', stockReturn: 'o1' }));
  // Units of a delivered order
  await assertFails(cancel(bob(), 'done', ['Ibuprofen', 'Paracetamol'], { uid: 'bob' }));
  await assertFails(place(unverified(), order()));
});

test('an order can only be reduced or cancelled while undelivered', async () => {
  const ref = doc(bob(), 'USERS/bob/ORDERS/o1');
  const [first, second] = order().cartList;
  await assertFails(updateDoc(ref, { delivered: true }));
  await assertFails(updateDoc(ref, { address: 'elsewhere' }));
  await assertFails(updateDoc(ref, { createdAt: serverTimestamp() }));
  await assertFails(updateDoc(ref, { cartList: [{ ...first, price: 1 }], quantities: { Ibuprofen: 2 } }));
  await assertFails(updateDoc(ref, { cartList: [second] }));
  await assertFails(updateDoc(ref, { cartList: [second], quantities: { Ibuprofen: 2 } }));
  await assertFails(updateDoc(ref, { cartList: [second], quantities: { Paracetamol: 9 } }));
  await assertFails(updateDoc(ref, { quantities: { Ibuprofen: 1, Paracetamol: 1 } }));
  await assertSucceeds(updateDoc(ref, { cartList: [second], quantities: { Paracetamol: 1 } }));
  await assertSucceeds(deleteDoc(ref));
  await assertFails(deleteDoc(doc(bob(), 'USERS/bob/ORDERS/done')));
});

test('orders of previous versions can be cancelled, but do not change the stock', async () => {
  const ref = doc(bob(), 'USERS/bob/ORDERS/legacy');
  await assertFails(updateDoc(doc(bob(), 'MEDICINES/Ibuprofen'), {
    availableUnits: 201, stockOrder: '', stockReturn: 'legacy', stockTime: serverTimestamp(),
  }));
  await assertFails(updateDoc(ref, { cartList: [paracetamol], quantities: { Paracetamol: 1 } }));
  await assertSucceeds(updateDoc(ref, { cartList: [paracetamol] }));
  await assertSucceeds(deleteDoc(ref));
});

test('cart items must match the catalogue', async () => {
  const add = (id, data) => setDoc(doc(alice(), `USERS/alice/CART/${id}`), data);
  await assertSucceeds(add('Ibuprofen', ibuprofen));
  await assertSucceeds(add('Ibuprofen', pack(ibuprofen, 10)));
  await assertFails(add('Ibuprofen', pack(ibuprofen, 0)));
  await assertFails(add('Ibuprofen', pack(ibuprofen, 11)));
  await assertFails(add('Ibuprofen', { ...ibuprofen, price: 1 }));
  await assertFails(add('Ibuprofen', { ...ibuprofen, discount: 1 }));
  await assertFails(add('SoldOut', { name: 'SoldOut', price: 10 }));
  await assertFails(add('Cheap', ibuprofen));
});

// The JavaScript SDK stores whole numbers as integers, but the app's Medicine.price is a double. The catalogue keeps
// integers, so this writes the cart item through the REST API with an explicit double, like the Android SDK does.
test('prices the app stores as doubles match whole-number catalogue prices', async () => {
  const { host, port } = env.emulators.firestore;
  const base64 = (value) => Buffer.from(JSON.stringify(value)).toString('base64url');
  const now = Math.floor(Date.now() / 1000);
  const token = `${base64({ alg: 'none', typ: 'JWT' })}.${base64({
    iss: 'https://securetoken.google.com/demo-glucoguide', aud: 'demo-glucoguide', iat: now, exp: now + 3600,
    auth_time: now, sub: 'alice', user_id: 'alice', email: 'alice@example.com', email_verified: true,
    firebase: { sign_in_provider: 'password', identities: {} },
  })}.`;
  const add = (price) => fetch(
    `http://${host}:${port}/v1/projects/demo-glucoguide/databases/(default)/documents/USERS/alice/CART/Ibuprofen`,
    {
      method: 'PATCH',
      headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' },
      body: JSON.stringify({
        fields: { name: { stringValue: 'Ibuprofen' }, price: { doubleValue: price }, quantity: { integerValue: '1' } },
      }),
    },
  );
  assert.equal((await add(75)).status, 200);
  assert.equal((await add(75.5)).status, 403);
});

test('appointments must use the price of the booked package', async () => {
  const book = (data) => setDoc(doc(alice(), 'USERS/alice/Appointments/a1'), data);
  await assertSucceeds(book(appointment()));
  await deleteDoc(doc(alice(), 'USERS/alice/Appointments/a1'));
  await assertFails(book(appointment({ price: 1 })));
  await assertFails(book(appointment({ packageId: 'missing' })));
  const { labId, ...withoutLab } = appointment();
  await assertFails(book(withoutLab));
});

test('doctor records are validated', async () => {
  const save = (data) => setDoc(doc(alice(), 'USERS/alice/DOCTOR/d'), data);
  await assertSucceeds(save(doctor()));
  await assertFails(save(doctor({ DOC_NAME: 'x'.repeat(101) })));
  await assertFails(save(doctor({ ROLE: 'admin' })));
  await assertFails(save(doctor({ DOC_STATUS: 'yes' })));
});
