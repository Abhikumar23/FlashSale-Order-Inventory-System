import { api } from './axios'

export function registerUser(username, password) {
  return api.post('/auth/register', { username, password })
}

export function loginUser(username, password) {
  return api.post('/auth/login', { username, password })
}
