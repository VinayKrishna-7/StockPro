import { createContext, useContext, useState } from 'react';
import api from '../services/api';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    const saved = localStorage.getItem('stockpro_user');
    return saved ? JSON.parse(saved) : null;
  });

  const persistSession = (data) => {
    localStorage.setItem('stockpro_token', data.token);
    const profile = {
      userId: data.userId,
      username: data.username,
      fullName: data.fullName,
      email: data.email,
      role: data.role
    };
    localStorage.setItem('stockpro_user', JSON.stringify(profile));
    setUser(profile);
    return profile;
  };

  const login = async (username, password) => {
    const { data } = await api.post('/auth/login', { username, password });
    return persistSession(data);
  };

  const signup = async (payload) => {
    const { data } = await api.post('/auth/signup', payload);
    return persistSession(data);
  };

  const logout = () => {
    localStorage.removeItem('stockpro_token');
    localStorage.removeItem('stockpro_user');
    setUser(null);
  };

  const hasRole = (...roles) => user && roles.includes(user.role);

  return (
    <AuthContext.Provider value={{ user, login, signup, logout, hasRole, isAuthenticated: !!user }}>
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => useContext(AuthContext);
