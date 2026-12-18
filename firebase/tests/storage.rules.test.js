import { readFileSync } from 'node:fs';
import { after, before, test } from 'node:test';
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing';

// Storage only holds the images of the catalogue. The app never uploads anything.
let env;
const image = new Uint8Array([0xff, 0xd8, 0xff, 0xd9]);
const metadata = { contentType: 'image/jpeg' };
const alice = () => env.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }).storage();
const anonymous = () => env.unauthenticatedContext().storage();
const upload = (storage, path) => Promise.resolve(storage.ref(path).put(image, metadata));

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-glucoguide',
    storage: { rules: readFileSync(new URL('../storage.rules', import.meta.url), 'utf8') },
  });
  await env.withSecurityRulesDisabled(async (context) => {
    await upload(context.storage(), 'medicines/ibuprofen.jpg');
    await upload(context.storage(), 'private/report.jpg');
  });
});
after(() => env.cleanup());

test('signed-in users can read catalogue images', async () => {
  await assertSucceeds(alice().ref('medicines/ibuprofen.jpg').getMetadata());
  await assertSucceeds(alice().ref('medicines/ibuprofen.jpg').getDownloadURL());
});

test('anonymous clients can read nothing', async () => {
  await assertFails(anonymous().ref('medicines/ibuprofen.jpg').getMetadata());
  await assertFails(anonymous().ref('medicines/ibuprofen.jpg').getDownloadURL());
});

test('files outside the catalogue cannot be read', async () => {
  await assertFails(alice().ref('private/report.jpg').getMetadata());
});

test('nobody can list, upload, replace or delete files', async () => {
  await assertFails(alice().ref('medicines').listAll());
  await assertFails(upload(alice(), 'medicines/ibuprofen.jpg'));
  await assertFails(upload(alice(), 'medicines/new.jpg'));
  await assertFails(upload(alice(), 'USERS/alice/photo.jpg'));
  await assertFails(upload(anonymous(), 'upload.jpg'));
  await assertFails(alice().ref('medicines/ibuprofen.jpg').delete());
});
