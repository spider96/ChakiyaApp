import React, { useState, useMemo, useCallback, useContext } from 'react';
import {
  View,
  ScrollView,
  Text,
  TextInput,
  TouchableOpacity,
  ActivityIndicator,
  Alert,
  RefreshControl,
  StyleSheet,
} from 'react-native';
import { useFocusEffect } from '@react-navigation/native';
import { UserPlus, Edit3, Power, Search } from 'lucide-react-native';
import SubHeader from '../components/SubHeader';
import { AuthContext } from '../auth/AuthContext';
import { getEffectiveSchoolId } from '../constants/config';
import { getTeachersBySchool, updateTeacherStatus } from '../services/teacherService';

export default function TeacherListScreen({ navigation }) {
  const { user } = useContext(AuthContext);
  const schoolId = getEffectiveSchoolId(user);

  const [teachers, setTeachers] = useState([]);
  const [searchQuery, setSearchQuery] = useState('');
  const [statusFilter, setStatusFilter] = useState('all'); // all | active | inactive
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);

  const loadTeachers = useCallback(async () => {
    try {
      const data = await getTeachersBySchool(schoolId);
      setTeachers(Array.isArray(data) ? data : []);
    } catch (error) {
      console.error('Failed to load teachers:', error);
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Failed to load teachers'
      );
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [schoolId]);

  useFocusEffect(
    useCallback(() => {
      loadTeachers();
    }, [loadTeachers])
  );

  const filteredTeachers = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return teachers.filter((t) => {
      const matchesStatus =
        statusFilter === 'all' ||
        (statusFilter === 'active' && t.enabled) ||
        (statusFilter === 'inactive' && !t.enabled);

      if (!matchesStatus) return false;
      if (!q) return true;

      return (
        (t.name || '').toLowerCase().includes(q) ||
        (t.username || '').toLowerCase().includes(q) ||
        (t.appointedSubject || '').toLowerCase().includes(q) ||
        (t.mobileNumber || '').includes(q)
      );
    });
  }, [teachers, searchQuery, statusFilter]);

  const handleToggleStatus = (teacher) => {
    const nextEnabled = !teacher.enabled;
    const actionLabel = nextEnabled ? 'Enable' : 'Disable';
    Alert.alert(
      `${actionLabel} Teacher`,
      `Are you sure you want to ${actionLabel.toLowerCase()} ${teacher.name}?`,
      [
        { text: 'Cancel', style: 'cancel' },
        {
          text: actionLabel,
          style: nextEnabled ? 'default' : 'destructive',
          onPress: async () => {
            try {
              const updated = await updateTeacherStatus(teacher.id, nextEnabled);
              setTeachers((prev) =>
                prev.map((item) =>
                  item.id === teacher.id
                    ? { ...item, enabled: updated?.enabled ?? nextEnabled }
                    : item
                )
              );
            } catch (error) {
              Alert.alert(
                'Error',
                error?.response?.data?.message || `Failed to ${actionLabel.toLowerCase()} teacher`
              );
            }
          },
        },
      ]
    );
  };

  return (
    <View style={styles.container}>
      <SubHeader title="Teachers Directory" />

      <ScrollView
        style={styles.scroll}
        contentContainerStyle={styles.scrollContent}
        refreshControl={
          <RefreshControl
            refreshing={refreshing}
            onRefresh={() => {
              setRefreshing(true);
              loadTeachers();
            }}
            colors={['#004a99']}
          />
        }
      >
        <TouchableOpacity
          style={styles.addBtn}
          onPress={() => navigation.navigate('ADD_TEACHER')}
        >
          <UserPlus color="white" size={18} />
          <Text style={styles.addBtnText}>Add New Teacher</Text>
        </TouchableOpacity>

        <View style={styles.filterCard}>
          <View style={styles.searchBox}>
            <Search color="#666" size={18} />
            <TextInput
              style={styles.searchInput}
              placeholder="Search by name, username, subject, mobile..."
              placeholderTextColor="#999"
              value={searchQuery}
              onChangeText={setSearchQuery}
            />
          </View>

          <View style={styles.tabsRow}>
            {['all', 'active', 'inactive'].map((tab) => (
              <TouchableOpacity
                key={tab}
                style={[styles.tabBtn, statusFilter === tab && styles.tabBtnActive]}
                onPress={() => setStatusFilter(tab)}
              >
                <Text
                  style={[
                    styles.tabText,
                    statusFilter === tab && styles.tabTextActive,
                  ]}
                >
                  {tab.toUpperCase()}
                </Text>
              </TouchableOpacity>
            ))}
          </View>
        </View>

        {loading ? (
          <View style={styles.centerBox}>
            <ActivityIndicator size="large" color="#004a99" />
          </View>
        ) : filteredTeachers.length === 0 ? (
          <View style={styles.centerBox}>
            <Text style={styles.emptyText}>No teachers found</Text>
          </View>
        ) : (
          filteredTeachers.map((teacher) => {
            const initial = (teacher.name || teacher.username || 'T')[0].toUpperCase();
            return (
              <View key={teacher.id} style={styles.card}>
                <View style={styles.cardTop}>
                  <View style={styles.avatarCircle}>
                    <Text style={styles.avatarText}>{initial}</Text>
                  </View>
                  <View style={styles.cardInfo}>
                    <View style={styles.nameRow}>
                      <Text style={styles.nameText}>{teacher.name}</Text>
                      <View
                        style={[
                          styles.statusBadge,
                          teacher.enabled ? styles.activeBadge : styles.inactiveBadge,
                        ]}
                      >
                        <Text style={styles.statusText}>
                          {teacher.enabled ? 'ACTIVE' : 'DISABLED'}
                        </Text>
                      </View>
                    </View>
                    <Text style={styles.metaText}>
                      @{teacher.username} • ID: {teacher.id}
                    </Text>
                    {(teacher.appointedSubject || teacher.teacherType) && (
                      <Text style={styles.subjectText}>
                        {[teacher.appointedSubject, teacher.teacherType]
                          .filter(Boolean)
                          .join(' • ')}
                      </Text>
                    )}
                    <Text style={styles.contactText}>
                      {teacher.mobileNumber} • {teacher.emailId}
                    </Text>
                  </View>
                </View>

                <View style={styles.actionsRow}>
                  <TouchableOpacity
                    style={[styles.actionBtn, styles.editBtn]}
                    onPress={() =>
                      navigation.navigate('UPDATE_TEACHER', {
                        userId: teacher.id,
                        teacherName: teacher.name,
                      })
                    }
                  >
                    <Edit3 color="white" size={15} />
                    <Text style={styles.actionText}>Edit Full Profile</Text>
                  </TouchableOpacity>

                  <TouchableOpacity
                    style={[
                      styles.actionBtn,
                      teacher.enabled ? styles.disableBtn : styles.enableBtn,
                    ]}
                    onPress={() => handleToggleStatus(teacher)}
                  >
                    <Power color="white" size={15} />
                    <Text style={styles.actionText}>
                      {teacher.enabled ? 'Disable' : 'Enable'}
                    </Text>
                  </TouchableOpacity>
                </View>
              </View>
            );
          })
        )}
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#f0f2f5' },
  scroll: { flex: 1 },
  scrollContent: { padding: 12, paddingBottom: 24 },
  addBtn: {
    backgroundColor: '#004a99',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    paddingVertical: 12,
    borderRadius: 6,
    marginBottom: 12,
    gap: 8,
    elevation: 2,
  },
  addBtnText: { color: 'white', fontWeight: '700', fontSize: 15 },
  filterCard: {
    backgroundColor: 'white',
    borderRadius: 6,
    padding: 12,
    marginBottom: 12,
    elevation: 2,
  },
  searchBox: {
    flexDirection: 'row',
    alignItems: 'center',
    borderWidth: 1,
    borderColor: '#ddd',
    borderRadius: 5,
    paddingHorizontal: 10,
    backgroundColor: '#f9f9f9',
  },
  searchInput: {
    flex: 1,
    paddingVertical: 8,
    paddingHorizontal: 8,
    fontSize: 14,
    color: '#333',
  },
  tabsRow: {
    flexDirection: 'row',
    gap: 8,
    marginTop: 10,
  },
  tabBtn: {
    flex: 1,
    paddingVertical: 6,
    borderRadius: 4,
    backgroundColor: '#eee',
    alignItems: 'center',
  },
  tabBtnActive: { backgroundColor: '#004a99' },
  tabText: { fontSize: 11, fontWeight: '700', color: '#555' },
  tabTextActive: { color: 'white' },
  centerBox: { paddingVertical: 50, alignItems: 'center' },
  emptyText: { fontSize: 15, color: '#777' },
  card: {
    backgroundColor: 'white',
    borderRadius: 6,
    padding: 14,
    marginBottom: 10,
    elevation: 2,
  },
  cardTop: { flexDirection: 'row', alignItems: 'flex-start' },
  avatarCircle: {
    width: 44,
    height: 44,
    borderRadius: 22,
    backgroundColor: '#004a99',
    justifyContent: 'center',
    alignItems: 'center',
    marginRight: 12,
  },
  avatarText: { color: 'white', fontWeight: 'bold', fontSize: 18 },
  cardInfo: { flex: 1 },
  nameRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    gap: 8,
  },
  nameText: { fontSize: 16, fontWeight: '700', color: '#222', flex: 1 },
  statusBadge: { paddingHorizontal: 8, paddingVertical: 2, borderRadius: 4 },
  activeBadge: { backgroundColor: '#d1fae5' },
  inactiveBadge: { backgroundColor: '#fee2e2' },
  statusText: { fontSize: 10, fontWeight: '700', color: '#111827' },
  metaText: { fontSize: 12, color: '#666', marginTop: 2 },
  subjectText: { fontSize: 12, color: '#004a99', fontWeight: '600', marginTop: 2 },
  contactText: { fontSize: 12, color: '#555', marginTop: 3 },
  actionsRow: {
    flexDirection: 'row',
    gap: 10,
    marginTop: 12,
    paddingTop: 10,
    borderTopWidth: 1,
    borderTopColor: '#eee',
  },
  actionBtn: {
    flex: 1,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    paddingVertical: 9,
    borderRadius: 5,
    gap: 6,
  },
  editBtn: { backgroundColor: '#0A5ED7' },
  disableBtn: { backgroundColor: '#d9534f' },
  enableBtn: { backgroundColor: '#10B981' },
  actionText: { color: 'white', fontWeight: '600', fontSize: 13 },
});
