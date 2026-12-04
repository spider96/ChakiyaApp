import React, { useContext } from 'react';
import { View, Text, TouchableOpacity, StyleSheet } from 'react-native';
import { Lock, ShieldAlert, Home, LogIn } from 'lucide-react-native';
import SubHeader from './SubHeader';
import { AuthContext } from '../auth/AuthContext';
import { getEffectiveRole, isGuestUser } from '../constants/roles';
import { navigate, goHome } from '../navigation/navigationService';

export default function RequireAuth({
  allowedRoles = ['ROLE_ADMIN', 'ROLE_TEACHER'],
  title = 'Restricted Section',
  guestMessage = 'This section is available only to logged-in school staff. As a Guest, you can view Notices, Exam Results, Faculty, and Gallery from the Home screen.',
  deniedMessage = 'You do not have permission to access this section.',
  children,
}) {
  const { user } = useContext(AuthContext);
  const guest = isGuestUser(user);
  const effectiveRole = getEffectiveRole(user);

  const authorized = !guest && allowedRoles.includes(effectiveRole);
  if (authorized) {
    return children;
  }

  return (
    <View style={styles.screen}>
      <SubHeader title={title} />
      <View style={styles.card}>
        {guest ? (
          <Lock color="#0B4DA2" size={34} />
        ) : (
          <ShieldAlert color="#B91C1C" size={34} />
        )}

        <Text style={styles.heading}>
          {guest ? 'Staff Login Required' : 'Access Denied'}
        </Text>
        <Text style={styles.message}>
          {guest ? guestMessage : deniedMessage}
        </Text>

        <View style={styles.actions}>
          {guest && (
            <TouchableOpacity
              style={styles.loginBtn}
              onPress={() => navigate('LOGIN')}
            >
              <LogIn color="#fff" size={16} />
              <Text style={styles.loginText}>Go to Login</Text>
            </TouchableOpacity>
          )}
          <TouchableOpacity style={styles.homeBtn} onPress={goHome}>
            <Home color="#0B4DA2" size={16} />
            <Text style={styles.homeText}>Back to Home</Text>
          </TouchableOpacity>
        </View>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: '#F8FAFC' },
  card: {
    margin: 20,
    padding: 24,
    backgroundColor: '#fff',
    borderRadius: 12,
    alignItems: 'center',
    elevation: 2,
  },
  heading: {
    marginTop: 12,
    fontSize: 18,
    fontWeight: '700',
    color: '#0F172A',
  },
  message: {
    marginTop: 8,
    fontSize: 13,
    color: '#475569',
    textAlign: 'center',
    lineHeight: 20,
  },
  actions: {
    flexDirection: 'row',
    gap: 10,
    marginTop: 18,
  },
  loginBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    backgroundColor: '#0B4DA2',
    paddingHorizontal: 16,
    paddingVertical: 10,
    borderRadius: 8,
  },
  loginText: { color: '#fff', fontWeight: '700', fontSize: 13 },
  homeBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    backgroundColor: '#EFF6FF',
    borderWidth: 1,
    borderColor: '#BFDBFE',
    paddingHorizontal: 16,
    paddingVertical: 10,
    borderRadius: 8,
  },
  homeText: { color: '#0B4DA2', fontWeight: '700', fontSize: 13 },
});
