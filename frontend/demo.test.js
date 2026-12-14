import test from 'node:test';
import assert from 'node:assert/strict';
import { createDemoApi } from './src/demo.js';

test('confirmed assignments survive sign-out until refresh', async () => {
  const demo = createDemoApi();
  await demo.request('allocations/draft','POST',{employeeId:1,projectIds:[1]});
  assert.equal((await demo.request('allocations/draft/review')).canConfirm,true);
  await demo.request('allocations/confirm','POST');
  demo.logout();
  const user = demo.login('maya@example.com','demo');
  assert.ok(demo.snapshot().projects[0].members.includes(user.id));
  demo.remove(1,user.id);
  assert.deepEqual(demo.snapshot().projects[0].members,[2]);
});

test('blocked bulk assignment leaves other projects untouched', async () => {
  const demo = createDemoApi();
  await demo.request('allocations/draft','POST',{employeeId:1,projectIds:[1,4]});
  await assert.rejects(demo.request('allocations/confirm','POST'));
  assert.deepEqual(demo.snapshot().projects[0].members,[2]);
});

test('account provisioning, password change, disable and deletion', async () => {
  const demo = createDemoApi();
  const email = 'test@example.com';
  const {id} = await demo.request('employees','POST',{name:'Test',email});
  demo.toggle(id,'temporary-demo');
  assert.equal(demo.login(email,'temporary-demo').temporary,true);
  demo.change(id,'temporary-demo','changed-demo');
  assert.equal(demo.login(email,'changed-demo').id,id);
  demo.toggle(id);
  assert.throws(()=>demo.login(email,'changed-demo'));
  demo.toggle(id);
  await demo.request('employees/'+id,'DELETE');
  assert.throws(()=>demo.login(email,'changed-demo'));
});

test('admin password changes only affect this demo', () => {
  const demo = createDemoApi();
  demo.change('admin','demo','temporary-admin');
  assert.throws(()=>demo.login('admin@example.com','demo'));
  assert.ok(demo.login('admin@example.com','temporary-admin').admin);
  assert.ok(createDemoApi().login('admin@example.com','demo').admin);
});
