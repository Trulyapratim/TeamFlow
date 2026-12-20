import test from 'node:test';
import assert from 'node:assert/strict';
import { login, logout, projectsWithMembers, request } from './src/apiClient.js';

test('session writes use a fresh CSRF token and handle empty responses', async t => {
  const replies = [
    Response.json({headerName:'X-CSRF-TOKEN',token:'first'}),
    Response.json({role:'ADMIN'}),
    Response.json({headerName:'X-CSRF-TOKEN',token:'second'}),
    new Response(null,{status:204})
  ];
  const fetch = t.mock.method(globalThis, 'fetch', async () => replies.shift());
  assert.equal((await login('admin','test')).role,'ADMIN');
  await logout();
  const calls = fetch.mock.calls.map(call => call.arguments);
  assert.deepEqual(calls.map(([url])=>url), [
    '/api/auth/csrf','/api/auth/login','/api/auth/csrf','/api/auth/logout'
  ]);
  assert.equal(calls[1][1].credentials,'same-origin');
  assert.equal(calls[1][1].headers['X-CSRF-TOKEN'],'first');
  assert.equal(calls[3][1].headers['X-CSRF-TOKEN'],'second');
});

test('assignment pages populate project teams including empty teams', async t => {
  const responses = [
    [{projectId:1},{projectId:2}],
    {content:[{projectId:1,employeeId:4}],last:false},
    {content:[{projectId:1,employeeId:5}],last:true}
  ];
  t.mock.method(globalThis,'fetch',async () => Response.json(responses.shift()));
  assert.deepEqual(await projectsWithMembers(), [
    {projectId:1,members:[4,5]}, {projectId:2,members:[]}
  ]);
});

test('missing drafts retain HTTP status for the allocation screen', async t => {
  t.mock.method(globalThis,'fetch',async () => new Response(null,{status:404}));
  await assert.rejects(request('admin/allocations/draft'),{status:404});
});

test('employee password rules apply before sending credentials', async t => {
  const {createLogin, changePassword} = await import('./src/apiClient.js');
  const fetch = t.mock.method(globalThis,'fetch',() => assert.fail('Unexpected request'));
  for (const password of ['short',' '.repeat(12),'é'.repeat(37)]) {
    await assert.rejects(createLogin(3,password), /12 characters/);
  }
  await assert.rejects(changePassword('same-password','same-password'), /different/);
  assert.equal(fetch.mock.calls.length,0);
});

test('provisioning preserves the backend conflict message', async t => {
  const {createLogin} = await import('./src/apiClient.js');
  const message = 'This employee already has a login.';
  t.mock.method(globalThis,'fetch',async (url, options) => {
    if (url === '/api/auth/csrf') return Response.json({headerName:'X-CSRF-TOKEN',token:'test'});
    assert.equal(url,'/api/admin/employees/3/account');
    assert.equal(options.method,'POST');
    assert.deepEqual(JSON.parse(options.body),{initialPassword:'temporary-test'});
    return Response.json({message},{status:409});
  });
  await assert.rejects(createLogin(3,'temporary-test'),{status:409,message});
});
