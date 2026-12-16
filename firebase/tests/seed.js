// Fills the local Firestore emulator with a sample catalogue. Never connects to production.
// Usage: npm run emulators (in another terminal), then npm run seed
const URL = 'http://127.0.0.1:8080/v1/projects/glucoguide-database/databases/(default)/documents';

const value = (input) => {
  if (typeof input === 'number') return Number.isInteger(input) ? { integerValue: input } : { doubleValue: input };
  if (input instanceof Date) return { timestampValue: input.toISOString() };
  if (Array.isArray(input)) return { arrayValue: { values: input.map(value) } };
  return { stringValue: input };
};

async function set(path, data) {
  const fields = Object.fromEntries(Object.entries(data).map(([key, input]) => [key, value(input)]));
  const response = await fetch(`${URL}/${path}`, {
    method: 'PATCH',
    // Bypasses the rules, only known to the emulator
    headers: { Authorization: 'Bearer owner', 'Content-Type': 'application/json' },
    body: JSON.stringify({ fields }),
  });
  if (!response.ok) throw new Error(`${path}: ${response.status} ${await response.text()}`);
}

const inDays = (days) => new Date(Date.now() + days * 24 * 60 * 60 * 1000);

const medicines = [
  ['Metformin 500 mg', 'Lowers the blood sugar in type 2 diabetes. Take with meals.', 42.5, 120, ['Metformin'], 640],
  ['Glimepiride 2 mg', 'Stimulates the release of insulin in type 2 diabetes.', 68, 6, ['Glimepiride'], 420],
  ['Glucose Tablets', 'Fast acting carbohydrates against low blood sugar.', 95, 200, ['Dextrose'], 500],
  ['Paracetamol', 'Relieves pain and fever.', 50, 80, ['Paracetamol'], 45],
  ['Lancets', 'Sterile lancets to take a drop of blood.', 149, 40, [], -20],
  ['Test Strips', 'Currently out of stock.', 499, 0, [], 300],
];
for (const [name, description, price, availableUnits, usedDrugs, daysUntilExpiry] of medicines) {
  await set(`MEDICINES/${encodeURIComponent(name)}`, {
    name, description, price, availableUnits, usedDrugs, manufacturingDate: inDays(-90), expiryDate: inDays(daysUntilExpiry),
  });
}

const labs = {
  city_lab: {
    data: { NAME: 'City Diagnostics', ADDRESS: '12 Park Street, Kolkata', CONTACT: '+91 00000 00001' },
    packages: {
      hba1c: { packageName: 'HbA1c Test', price: 450, description: 'Average blood sugar of the last three months.', prerequisites: 'No fasting required.', image: '' },
      lipid: { packageName: 'Lipid Profile', price: 700, description: 'Cholesterol and triglycerides.', prerequisites: 'Fast for 10 to 12 hours.', image: '' },
    },
  },
  care_lab: {
    data: { NAME: 'CarePlus Labs', ADDRESS: '8 Lake Road, Kolkata', CONTACT: '+91 00000 00002' },
    packages: {
      fasting: { packageName: 'Fasting Blood Sugar', price: 120, description: 'Blood sugar after a night without food.', prerequisites: 'Fast for 8 hours.', image: '' },
    },
  },
};
const index = { COUNT: Object.keys(labs).length };
for (const [position, [id, { data, packages }]] of Object.entries(labs).entries()) {
  index[`Lab_${position + 1}_ID`] = id;
  await set(`LAB_TEST_DATA/${id}`, data);
  for (const [packageId, offer] of Object.entries(packages)) {
    await set(`LAB_TEST_DATA/${id}/LAB_INFO/${packageId}`, offer);
  }
}
await set('LAB_TEST_DATA/Lab_List', index);
await set('USERS/TOTAL_USERS', { COUNT: 0 });
console.log('Seeded the emulator');
