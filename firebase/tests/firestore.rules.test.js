import { readFileSync } from 'node:fs';
import { after, before, beforeEach, test } from 'node:test';
import {
  assertFails, assertSucceeds, initializeTestEnvironment,
} from '@firebase/rules-unit-testing';
import {
  collection, deleteDoc, doc, getDoc, getDocs, increment, setDoc, updateDoc, writeBatch,
} from 'firebase/firestore';

let env;
const alice = () => env.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }).firestore();
const bob = () => env.authenticatedContext('bob', { email: 'bob@example.com', email_verified: true }).firestore();
const unverified = () => env.authenticatedContext('alice', { email: 'alice@example.com', email_verified: false }).firestore();
const anonymous = () => env.unauthenticatedContext().firestore();

const ibuprofen = { name: 'Ibuprofen', price: 75, availableUnits: 200 };
const paracetamol = { name: 'Paracetamol', price: 50, availableUnits: 150 };
const order = (overrides = {}) => ({
  cartList: [ibuprofen, paracetamol], address: '1 Test Street', dateTime: '2030-01-01 10:00',
  paymentMethod: 'Cash on Delivery', delivered: false, orderId: 'o1', ...overrides,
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

test('orders must use catalogue prices', async () => {
  const place = (data) => setDoc(doc(alice(), `USERS/alice/ORDERS/${data.orderId}`), data);
  await assertSucceeds(place(order()));
  await assertFails(place(order({ orderId: 'o2', cartList: [{ ...ibuprofen, price: 1 }] })));
  await assertFails(place(order({ orderId: 'o2', cartList: [{ ...ibuprofen, price: -75 }] })));
  await assertFails(place(order({ orderId: 'o2', cartList: [ibuprofen, { ...paracetamol, price: 0 }] })));
  await assertFails(place(order({ orderId: 'o2', cartList: [{ name: 'Unknown', price: 1 }] })));
  await assertFails(place(order({ orderId: 'o2', cartList: [{ name: 'SoldOut', price: 10 }] })));
  await assertFails(place(order({ orderId: 'o2', cartList: [] })));
});

test('orders allow ten items and reject eleven', async () => {
  const items = Array.from({ length: 11 }, (_, i) => ({ name: `M${i}`, price: i + 1, availableUnits: 5 }));
  await assertSucceeds(setDoc(doc(alice(), 'USERS/alice/ORDERS/o1'), order({ cartList: items.slice(0, 10) })));
  await assertFails(setDoc(doc(alice(), 'USERS/alice/ORDERS/o2'), order({ orderId: 'o2', cartList: items })));
  const lastWrong = items.slice(0, 10).map((item, i) => (i === 9 ? { ...item, price: 0 } : item));
  await assertFails(setDoc(doc(alice(), 'USERS/alice/ORDERS/o3'), order({ orderId: 'o3', cartList: lastWrong })));
});

test('orders cannot be created as delivered or with unknown fields', async () => {
  const place = (data) => setDoc(doc(alice(), 'USERS/alice/ORDERS/o1'), data);
  await assertFails(place(order({ delivered: true })));
  await assertFails(place(order({ paid: true })));
  await assertFails(place(order({ paymentMethod: 'Free' })));
  await assertFails(place(order({ address: '' })));
});

test('an order can only be reduced or cancelled while undelivered', async () => {
  const ref = doc(bob(), 'USERS/bob/ORDERS/o1');
  await assertFails(updateDoc(ref, { delivered: true }));
  await assertFails(updateDoc(ref, { address: 'elsewhere' }));
  await assertFails(updateDoc(ref, { cartList: [{ ...ibuprofen, price: 1 }] }));
  await assertSucceeds(updateDoc(ref, { cartList: [paracetamol] }));
  await assertSucceeds(deleteDoc(ref));
  await assertFails(deleteDoc(doc(bob(), 'USERS/bob/ORDERS/done')));
});

test('cart items must match the catalogue', async () => {
  const add = (id, data) => setDoc(doc(alice(), `USERS/alice/CART/${id}`), data);
  await assertSucceeds(add('Ibuprofen', ibuprofen));
  await assertFails(add('Ibuprofen', { ...ibuprofen, price: 1 }));
  await assertFails(add('Cheap', ibuprofen));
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
