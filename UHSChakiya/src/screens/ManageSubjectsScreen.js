import React, { useState, useCallback, useContext } from 'react';
import {
  View,
  ScrollView,
  Text,
  TextInput,
  TouchableOpacity,
  ActivityIndicator,
  Alert,
  Modal,
  RefreshControl,
  StyleSheet,
} from 'react-native';
import { useFocusEffect } from '@react-navigation/native';
import { Plus, Edit3, Power, Trash2, BookOpen, ShieldAlert } from 'lucide-react-native';
import SubHeader from '../components/SubHeader';
import { AuthContext } from '../auth/AuthContext';
import { getEffectiveSchoolId } from '../constants/config';
import {
  getSubjects,
  createSubject,
  updateSubject,
  toggleSubjectActive,
  deleteSubject,
} from '../services/subjectService';

export default function ManageSubjectsScreen() {
  const { user } = useContext(AuthContext);
  const isAdmin = user?.role === 'ROLE_ADMIN';
  const schoolId = getEffectiveSchoolId(user);

  const [subjects, setSubjects] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);

  const [modalVisible, setModalVisible] = useState(false);
  const [editingSubject, setEditingSubject] = useState(null);
  const [name, setName] = useState('');
  const [code, setCode] = useState('');
  const [description, setDescription] = useState('');
  const [saving, setSaving] = useState(false);

  const loadSubjects = useCallback(async () => {
    if (!isAdmin) {
      setLoading(false);
      setRefreshing(false);
      return;
    }
    try {
      const data = await getSubjects(schoolId, false);
      setSubjects(Array.isArray(data) ? data : []);
    } catch (error) {
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Failed to load subjects'
      );
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [isAdmin, schoolId]);

  useFocusEffect(
    useCallback(() => {
      loadSubjects();
    }, [loadSubjects])
  );

  const openCreateModal = () => {
    setEditingSubject(null);
    setName('');
    setCode('');
    setDescription('');
    setModalVisible(true);
  };

  const openEditModal = (subj) => {
    setEditingSubject(subj);
    setName(subj.name || '');
    setCode(subj.code || '');
    setDescription(subj.description || '');
    setModalVisible(true);
  };

  const handleSave = async () => {
    if (!name.trim()) {
      Alert.alert('Validation Error', 'Subject name is required.');
      return;
    }
    setSaving(true);
    try {
      const payload = {
        name: name.trim(),
        code: code.trim() || null,
        description: description.trim() || null,
      };
      if (editingSubject) {
        await updateSubject(schoolId, editingSubject.id, payload);
      } else {
        await createSubject(schoolId, payload);
      }
      setModalVisible(false);
      await loadSubjects();
    } catch (error) {
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Failed to save subject'
      );
    } finally {
      setSaving(false);
    }
  };

  const handleToggleActive = async (subj) => {
    try {
      await toggleSubjectActive(schoolId, subj.id);
      await loadSubjects();
    } catch (error) {
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Failed to update status'
      );
    }
  };

  const handleDelete = (subj) => {
    Alert.alert(
      'Delete Subject',
      `Delete "${subj.name}"? Subjects used in exams cannot be deleted and should be deactivated instead.`,
      [
        { text: 'Cancel', style: 'cancel' },
        {
          text: 'Delete',
          style: 'destructive',
          onPress: async () => {
            try {
              await deleteSubject(schoolId, subj.id);
              await loadSubjects();
            } catch (error) {
              Alert.alert(
                'Cannot Delete',
                error?.response?.data?.message || 'Failed to delete subject'
              );
            }
          },
        },
      ]
    );
  };

  if (!isAdmin) {
    return (
      <View style={styles.screen}>
        <SubHeader title="Master Subjects" />
        <View style={styles.restrictedCard}>
          <ShieldAlert color="#B91C1C" size={32} />
          <Text style={styles.restrictedTitle}>Admin Access Only</Text>
        </View>
      </View>
    );
  }

  return (
    <View style={styles.screen}>
      <SubHeader title="Master Subjects" />

      <ScrollView
        style={styles.scroll}
        contentContainerStyle={styles.scrollContent}
        refreshControl={
          <RefreshControl
            refreshing={refreshing}
            onRefresh={() => {
              setRefreshing(true);
              loadSubjects();
            }}
          />
        }
      >
        <View style={styles.topRow}>
          <Text style={styles.countText}>
            School Subjects ({subjects.length})
          </Text>
          <TouchableOpacity style={styles.addBtn} onPress={openCreateModal}>
            <Plus size={16} color="#fff" />
            <Text style={styles.addBtnText}>Add Subject</Text>
          </TouchableOpacity>
        </View>

        {loading ? (
          <View style={styles.centerBox}>
            <ActivityIndicator size="large" color="#0B4DA2" />
          </View>
        ) : subjects.length === 0 ? (
          <View style={styles.emptyCard}>
            <BookOpen size={36} color="#94A3B8" />
            <Text style={styles.emptyTitle}>No Master Subjects Yet</Text>
            <Text style={styles.emptySub}>
              Add subjects like Mathematics, Physics, Chemistry, English, or Hindi so they appear in the exam assignment dropdown.
            </Text>
          </View>
        ) : (
          subjects.map((subj) => (
            <View key={subj.id} style={styles.card}>
              <View style={styles.cardMain}>
                <View style={styles.cardTitleRow}>
                  <Text style={styles.cardTitle}>{subj.name}</Text>
                  {Boolean(subj.code) && (
                    <View style={styles.codeBadge}>
                      <Text style={styles.codeText}>{subj.code}</Text>
                    </View>
                  )}
                  <View
                    style={[
                      styles.statusBadge,
                      subj.active ? styles.activeBadge : styles.inactiveBadge,
                    ]}
                  >
                    <Text
                      style={[
                        styles.statusText,
                        subj.active ? styles.activeText : styles.inactiveText,
                      ]}
                    >
                      {subj.active ? 'Active' : 'Inactive'}
                    </Text>
                  </View>
                </View>
                {Boolean(subj.description) && (
                  <Text style={styles.cardDesc}>{subj.description}</Text>
                )}
              </View>

              <View style={styles.actionsRow}>
                <TouchableOpacity
                  style={styles.iconBtn}
                  onPress={() => openEditModal(subj)}
                >
                  <Edit3 size={16} color="#0B4DA2" />
                </TouchableOpacity>
                <TouchableOpacity
                  style={styles.iconBtn}
                  onPress={() => handleToggleActive(subj)}
                >
                  <Power
                    size={16}
                    color={subj.active ? '#D97706' : '#16A34A'}
                  />
                </TouchableOpacity>
                <TouchableOpacity
                  style={styles.iconBtn}
                  onPress={() => handleDelete(subj)}
                >
                  <Trash2 size={16} color="#DC2626" />
                </TouchableOpacity>
              </View>
            </View>
          ))
        )}
      </ScrollView>

      <Modal
        visible={modalVisible}
        transparent
        animationType="fade"
        onRequestClose={() => !saving && setModalVisible(false)}
      >
        <View style={styles.modalBackdrop}>
          <View style={styles.modalCard}>
            <Text style={styles.modalTitle}>
              {editingSubject ? 'Edit Subject' : 'Add Master Subject'}
            </Text>

            <Text style={styles.label}>Subject Name *</Text>
            <TextInput
              style={styles.input}
              placeholder="e.g., Physics"
              placeholderTextColor="#94A3B8"
              value={name}
              onChangeText={setName}
            />

            <Text style={styles.label}>Subject Code (Optional)</Text>
            <TextInput
              style={styles.input}
              placeholder="e.g., PHY-12"
              placeholderTextColor="#94A3B8"
              autoCapitalize="characters"
              value={code}
              onChangeText={setCode}
            />

            <Text style={styles.label}>Description (Optional)</Text>
            <TextInput
              style={[styles.input, styles.textArea]}
              placeholder="Optional notes"
              placeholderTextColor="#94A3B8"
              multiline
              value={description}
              onChangeText={setDescription}
            />

            <View style={styles.modalActions}>
              <TouchableOpacity
                style={styles.cancelBtn}
                disabled={saving}
                onPress={() => setModalVisible(false)}
              >
                <Text style={styles.cancelText}>Cancel</Text>
              </TouchableOpacity>
              <TouchableOpacity
                style={[styles.saveBtn, saving && styles.disabledBtn]}
                disabled={saving}
                onPress={handleSave}
              >
                {saving ? (
                  <ActivityIndicator size="small" color="#fff" />
                ) : (
                  <Text style={styles.saveText}>Save</Text>
                )}
              </TouchableOpacity>
            </View>
          </View>
        </View>
      </Modal>
    </View>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: '#F8FAFC' },
  scroll: { flex: 1 },
  scrollContent: { padding: 14, paddingBottom: 32 },
  topRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 14,
  },
  countText: { fontSize: 16, fontWeight: '700', color: '#0F172A' },
  addBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    backgroundColor: '#0B4DA2',
    paddingHorizontal: 14,
    paddingVertical: 9,
    borderRadius: 8,
  },
  addBtnText: { color: '#fff', fontWeight: '700', fontSize: 13 },
  centerBox: { paddingVertical: 40, alignItems: 'center' },
  emptyCard: {
    backgroundColor: '#fff',
    borderRadius: 10,
    padding: 28,
    alignItems: 'center',
    elevation: 1,
  },
  emptyTitle: { marginTop: 10, fontSize: 16, fontWeight: '700', color: '#1E293B' },
  emptySub: { marginTop: 6, fontSize: 13, color: '#64748B', textAlign: 'center', lineHeight: 19 },
  card: {
    backgroundColor: '#fff',
    borderRadius: 10,
    padding: 14,
    marginBottom: 10,
    elevation: 2,
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  cardMain: { flex: 1, paddingRight: 10 },
  cardTitleRow: { flexDirection: 'row', flexWrap: 'wrap', alignItems: 'center', gap: 6 },
  cardTitle: { fontSize: 15, fontWeight: '700', color: '#0F172A' },
  codeBadge: {
    backgroundColor: '#E2E8F0',
    paddingHorizontal: 7,
    paddingVertical: 2,
    borderRadius: 4,
  },
  codeText: { fontSize: 11, fontWeight: '700', color: '#334155' },
  statusBadge: { paddingHorizontal: 7, paddingVertical: 2, borderRadius: 4 },
  activeBadge: { backgroundColor: '#DCFCE7' },
  inactiveBadge: { backgroundColor: '#FEE2E2' },
  statusText: { fontSize: 11, fontWeight: '700' },
  activeText: { color: '#15803D' },
  inactiveText: { color: '#B91C1C' },
  cardDesc: { marginTop: 4, fontSize: 12, color: '#64748B' },
  actionsRow: { flexDirection: 'row', gap: 8 },
  iconBtn: {
    padding: 7,
    borderRadius: 6,
    backgroundColor: '#F1F5F9',
  },
  restrictedCard: {
    margin: 20,
    padding: 24,
    backgroundColor: '#fff',
    borderRadius: 10,
    alignItems: 'center',
  },
  restrictedTitle: { marginTop: 10, fontSize: 17, fontWeight: '700', color: '#B91C1C' },
  modalBackdrop: {
    flex: 1,
    backgroundColor: 'rgba(15, 23, 42, 0.5)',
    justifyContent: 'center',
    padding: 20,
  },
  modalCard: { backgroundColor: '#fff', borderRadius: 12, padding: 16 },
  modalTitle: { fontSize: 17, fontWeight: '700', color: '#0F172A', marginBottom: 12 },
  label: { fontSize: 13, fontWeight: '600', color: '#334155', marginBottom: 5 },
  input: {
    borderWidth: 1,
    borderColor: '#CBD5E1',
    borderRadius: 8,
    paddingHorizontal: 12,
    paddingVertical: 10,
    fontSize: 14,
    color: '#0F172A',
    marginBottom: 12,
    backgroundColor: '#F8FAFC',
  },
  textArea: { minHeight: 68, textAlignVertical: 'top' },
  modalActions: { flexDirection: 'row', justifyContent: 'flex-end', gap: 10, marginTop: 4 },
  cancelBtn: { paddingHorizontal: 14, paddingVertical: 10, borderRadius: 8, backgroundColor: '#F1F5F9' },
  cancelText: { color: '#475569', fontWeight: '600' },
  saveBtn: {
    paddingHorizontal: 18,
    paddingVertical: 10,
    borderRadius: 8,
    backgroundColor: '#0B4DA2',
    minWidth: 80,
    alignItems: 'center',
  },
  saveText: { color: '#fff', fontWeight: '700' },
  disabledBtn: { opacity: 0.6 },
});
