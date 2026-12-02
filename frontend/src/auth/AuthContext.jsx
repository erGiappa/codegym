import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { apiRequest } from '../api/client.js';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  const loadCurrentUser = useCallback(async () => {
    try {
      setUser(await apiRequest('/auth/me'));
    } catch {
      setUser(null);
    }
  }, []);

  useEffect(() => {
    loadCurrentUser().finally(() => setLoading(false));
  }, [loadCurrentUser]);

  const login = async (username, password) => {
    await apiRequest('/auth/login', { method: 'POST', form: { username, password } });
    await loadCurrentUser();
  };

  const logout = async () => {
    await apiRequest('/auth/logout', { method: 'POST' });
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, loading, login, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
