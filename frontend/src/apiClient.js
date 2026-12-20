export const allocation = 'admin/allocations';

export async function request(path, method = 'GET', data) {
  const headers = { Accept: 'application/json' };
  if (method !== 'GET') {
    const csrf = await request('auth/csrf');
    headers[csrf.headerName] = csrf.token;
  }
  if (data !== undefined) headers['Content-Type'] = 'application/json';
  const response = await fetch('/api/' + path, {
    method, headers, credentials: 'same-origin', body: JSON.stringify(data)
  });
  if (response.status === 204) return;
  const result = await response.json().catch(() => null);
  if (!response.ok) {
    if (response.status === 401 && path !== 'auth/login') {
      window.dispatchEvent(new Event('session-ended'));
    }
    const fields = Object.entries(result?.fieldErrors ?? {}).map(([key, value]) => key + ': ' + value);
    const message = path === 'auth/login' && response.status === 401
      ? 'Incorrect username or password.'
      : fields.join(', ') || result?.message || 'Request failed (' + response.status + ')';
    throw Object.assign(new Error(message), {status: response.status});
  }
  if (result === null) throw new Error('Invalid API response. Check the backend connection.');
  return result;
}

export const login = (username, password) => request('auth/login', 'POST', {username, password});
export const getCurrentUser = () => request('auth/me');
export const logout = () => request('auth/logout', 'POST');
function validatePassword(value) {
  if (!value?.trim() || value.length < 12 || new TextEncoder().encode(value).length > 72) {
    throw new Error('Use at least 12 characters and at most 72 UTF-8 bytes. A password cannot be only spaces.');
  }
}

export async function changePassword(currentPassword, newPassword) {
  validatePassword(newPassword);
  if (currentPassword === newPassword) throw new Error('Choose a different new password.');
  return request('auth/change-password', 'POST', {currentPassword, newPassword});
}

export async function createLogin(employeeId, initialPassword) {
  validatePassword(initialPassword);
  return request(`admin/employees/${employeeId}/account`, 'POST', {initialPassword});
}

export async function projectsWithMembers() {
  const projects = await request('projects');
  const members = new Map(projects.map(p => [p.projectId, []]));
  for (let page = 0; ; page++) {
    const result = await request(allocation + '?size=100&page=' + page);
    for (const row of result.content) members.get(row.projectId)?.push(row.employeeId);
    if (result.last) break;
  }
  return projects.map(p => ({...p, members: members.get(p.projectId)}));
}

export async function staffing() {
  const [employees, projects] = await Promise.all([request('employees'), projectsWithMembers()]);
  return {employees, projects};
}

export async function accounts() {
  const [employees, access] = await Promise.all([request('employees'), request('admin/accounts')]);
  const byEmployee = new Map(access.map(a => [a.employeeId, a]));
  return employees.map(e => ({...e, ...byEmployee.get(e.id)}));
}

export async function profile() {
  const [employee, mine] = await Promise.all([request('employee/me'), request('employee/my-projects')]);
  return {employee, mine};
}
