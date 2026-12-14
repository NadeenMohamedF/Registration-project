import React, { createContext, useContext, useState } from 'react';

// Decode the JWT payload (roles come from the token, the server still enforces them).
export function decodeToken(token) {
  try {
    const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    return JSON.parse(decodeURIComponent(escape(atob(payload))));
  } catch {
    return null;
  }
}

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [token, setToken] = useState(localStorage.getItem('token'));
  const [name, setName] = useState(localStorage.getItem('name') || '');
  const claims = token ? decodeToken(token) : null;
  const expired = claims?.exp && claims.exp * 1000 < Date.now();
  const user = claims && !expired ? { userId: claims.userId, role: claims.role, email: claims.sub, name: claims.name || name } : null;

  const login = (res) => {
    localStorage.setItem('token', res.token);
    localStorage.setItem('name', res.name);
    setToken(res.token);
    setName(res.name);
  };
  const logout = () => {
    localStorage.removeItem('token');
    localStorage.removeItem('name');
    setToken(null);
  };
  return <AuthContext.Provider value={{ user, login, logout }}>{children}</AuthContext.Provider>;
}

export const useAuth = () => useContext(AuthContext);
