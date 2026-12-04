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
import { Plus, Edit3, Power, Trash2, ShieldAlert } from 'lucide-react-native';
import SubHeader from '../components/SubHeader';
import { AuthContext } from '../auth/AuthContext';
import useSchoolClasses from '../services/classService';

export default function ManageClassesScreen() {
  const { user } = useContext(AuthContext);
  const isAdmin = user?.role === 'ROLE_ADMIN';

  const {
    getAllSchoolClasses,
    addSchoolClass,
    updateSchoolClass,
    deactivateSchoolClass,
    activateSchoolClass,
    deleteSchoolClass,
  } = useSchoolClasses();

  const [classes, setClasses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);

  const [modalVisible, setModalVisible] = useState(false);
  const [editingClass, setEditingClass] = useState(null);
  const [className, setClassName] = useState('');
  const [section, setSection] = useState('');
  const [academicYear, setAcademicYear] = useState('2025-2026');
  const [saving, setSaving] = useState(false);

  const loadClasses = useCallback(async () => {
    if (!isAdmin) {
      setClasses([]);
      setLoading(false);
      setRefreshing(false);
      return;
    }

    try {
      const data = await getAllSchoolClasses();
      setClasses(Array.isArray(data) ? data : []);
    } catch (error) {
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Failed to load classes'
      );
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [isAdmin, getAllSchoolClasses]);

  useFocusEffect(
    useCallback(() => {
      loadClasses();
    }, [loadClasses])
  );

  const openCreateModal = () => {
    setEditingClass(null);
    setClassName('');
    setSection('');
    setAcademicYear('2025-2026');
    setModalVisible(true);
  };

  const openEditModal = (cls) => {
    setEditingClass(cls);
    setClassName(cls.className || '');
    setSection(cls.section || '');
    setAcademicYear(cls.academicYear || '2025-2026');
    setModalVisible(true);
  };

  const handleSave = async () => {
    if (!className.trim() || !section.trim() || !academicYear.trim()) {
      Alert.alert('Validation Error', 'Class Name, Section, and Academic Year are required.');
      return;
    }

    try {
      setSaving(true);
      const payload = {
        className: className.trim(),
        section: section.trim().toUpperCase(),
        academicYear: academicYear.trim(),
      };

      if (editingClass) {
        await updateSchoolClass(editingClass.id, payload);
        Alert.alert('Success', 'Class updated successfully');
      } else {
        await addSchoolClass(payload);
        Alert.alert('Success', 'Class created successfully');
      }
      setModalVisible(false);
      loadClasses();
    } catch (error) {
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Failed to save class'
      );
    } finally {
      setSaving(false);
    }
  };

  const handleToggleActive = (cls) => {
    const nextActive = !cls.active;
    const label = nextActive ? 'Activate' : 'Deactivate';
    Alert.alert(
      `${label} Class`,
      `Are you sure you want to ${label.toLowerCase()} Class ${cls.className} - ${cls.section} (${cls.academicYear})?`,
      [
        { text: 'Cancel', style: 'cancel' },
        {
          text: label,
          onPress: async () => {
            try {
              if (nextActive) {
                await activateSchoolClass(cls.id);
              } else {
                await deactivateSchoolClass(cls.id);
              }
              loadClasses();
            } catch (error) {
              Alert.alert(
                'Error',
                error?.response?.data?.message || `Failed to ${label.toLowerCase()} class`
              );
            }
          },
        },
      ]
    );
  };

  const handleDelete = (cls) => {
    Alert.alert(
      'Delete Class',
      `Delete Class ${cls.className} - ${cls.section} (${cls.academicYear})? Classes with enrolled students cannot be deleted.`,
      [
        { text: 'Cancel', style: 'cancel' },
        {
          text: 'Delete',
          style: 'destructive',
          onPress: async () => {
            try {
              await deleteSchoolClass(cls.id);
              Alert.alert('Success', 'Class deleted successfully');
              loadClasses();
            } catch (error) {
              Alert.alert(
                'Error',
                error?.response?.data?.message || 'Failed to delete class'
              );
            }
          },
        },
      ]
    );
  };

  if (!isAdmin) {
    return (
      <View style={styles.container}>
        <SubHeader title="Manage Academic Classes" />
        <View style={styles.restrictedCard}>
          <ShieldAlert color="#B91C1C" size={32} />
          <Text style={styles.restrictedTitle}>Admin Access Only</Text>
          <Text style={styles.restrictedSubtitle}>
            Only administrators are permitted to manage academic classes.
          </Text>
        </View>
      </View>
    );
  }

  return (
    <View style={styles.container}>
      <SubHeader title="Manage Academic Classes" />

      <ScrollView
        style={styles.scroll}
        contentContainerStyle={styles.scrollContent}
        refreshControl={
          <RefreshControl
            refreshing={refreshing}
            onRefresh={() => {
              setRefreshing(true);
              loadClasses();
            }}
            colors={['#004a99']}
          />
        }
      >
        {isAdmin && (
          <TouchableOpacity style={styles.addBtn} onPress={openCreateModal}>
            <Plus color="white" size={18} />
            <Text style={styles.addBtnText}>Add New Class / Section</Text>
          </TouchableOpacity>
        )}

        {loading ? (
          <View style={styles.centerBox}>
            <ActivityIndicator size="large" color="#004a99" />
          </View>
        ) : classes.length === 0 ? (
          <View style={styles.centerBox}>
            <Text style={styles.emptyText}>No classes found</Text>
          </View>
        ) : (
          classes.map((cls) => (
            <View key={cls.id} style={styles.card}>
              <View style={styles.cardHeader}>
                <View>
                  <Text style={styles.classTitle}>
                    Class {cls.className} - Section {cls.section}
                  </Text>
                  <Text style={styles.yearText}>
                    Session: {cls.academicYear} • ID: {cls.id}
                  </Text>
                </View>
                <View
                  style={[
                    styles.badge,
                    cls.active ? styles.activeBadge : styles.inactiveBadge,
                  ]}
                >
                  <Text style={styles.badgeText}>
                    {cls.active ? 'ACTIVE' : 'INACTIVE'}
                  </Text>
                </View>
              </View>

              {isAdmin && (
                <View style={styles.actionsRow}>
                  <TouchableOpacity
                    style={[styles.actionBtn, styles.editBtn]}
                    onPress={() => openEditModal(cls)}
                  >
                    <Edit3 color="white" size={14} />
                    <Text style={styles.actionText}>Edit</Text>
                  </TouchableOpacity>

                  <TouchableOpacity
                    style={[
                      styles.actionBtn,
                      cls.active ? styles.warnBtn : styles.enableBtn,
                    ]}
                    onPress={() => handleToggleActive(cls)}
                  >
                    <Power color="white" size={14} />
                    <Text style={styles.actionText}>
                      {cls.active ? 'Deactivate' : 'Activate'}
                    </Text>
                  </TouchableOpacity>

                  <TouchableOpacity
                    style={[styles.actionBtn, styles.deleteBtn]}
                    onPress={() => handleDelete(cls)}
                  >
                    <Trash2 color="white" size={14} />
                    <Text style={styles.actionText}>Delete</Text>
                  </TouchableOpacity>
                </View>
              )}
            </View>
          ))
        )}
      </ScrollView>

      <Modal
        visible={modalVisible}
        transparent
        animationType="fade"
        onRequestClose={() => setModalVisible(false)}
      >
        <View style={styles.modalOverlay}>
          <View style={styles.modalCard}>
            <Text style={styles.modalTitle}>
              {editingClass ? 'Edit Class' : 'Add New Class'}
            </Text>

            <Text style={styles.label}>Class Name *</Text>
            <TextInput
              style={styles.input}
              placeholder="e.g. 9, 10, 11, 12"
              placeholderTextColor="#999"
              value={className}
              onChangeText={setClassName}
              editable={!saving}
            />

            <Text style={styles.label}>Section *</Text>
            <TextInput
              style={styles.input}
              placeholder="e.g. A, B, Science"
              placeholderTextColor="#999"
              value={section}
              onChangeText={setSection}
              editable={!saving}
            />

            <Text style={styles.label}>Academic Year *</Text>
            <TextInput
              style={styles.input}
              placeholder="e.g. 2025-2026"
              placeholderTextColor="#999"
              value={academicYear}
              onChangeText={setAcademicYear}
              editable={!saving}
            />

            <View style={styles.modalButtons}>
              <TouchableOpacity
                style={[styles.modalBtn, styles.cancelBtn]}
                onPress={() => setModalVisible(false)}
                disabled={saving}
              >
                <Text style={styles.cancelText}>Cancel</Text>
              </TouchableOpacity>

              <TouchableOpacity
                style={[styles.modalBtn, styles.saveBtn]}
                onPress={handleSave}
                disabled={saving}
              >
                <Text style={styles.saveText}>
                  {saving ? 'Saving...' : editingClass ? 'Update' : 'Create'}
                </Text>
              </TouchableOpacity>
            </View>
          </View>
        </View>
      </Modal>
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
  centerBox: { paddingVertical: 50, alignItems: 'center' },
  emptyText: { fontSize: 15, color: '#777' },
  card: {
    backgroundColor: 'white',
    borderRadius: 6,
    padding: 14,
    marginBottom: 10,
    elevation: 2,
  },
  cardHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'flex-start',
  },
  classTitle: { fontSize: 16, fontWeight: '700', color: '#222' },
  yearText: { fontSize: 12, color: '#666', marginTop: 3 },
  badge: { paddingHorizontal: 8, paddingVertical: 3, borderRadius: 4 },
  activeBadge: { backgroundColor: '#d1fae5' },
  inactiveBadge: { backgroundColor: '#fee2e2' },
  badgeText: { fontSize: 10, fontWeight: '700', color: '#111827' },
  actionsRow: {
    flexDirection: 'row',
    gap: 8,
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
    paddingVertical: 8,
    borderRadius: 5,
    gap: 5,
  },
  editBtn: { backgroundColor: '#0A5ED7' },
  warnBtn: { backgroundColor: '#f38120' },
  enableBtn: { backgroundColor: '#10B981' },
  deleteBtn: { backgroundColor: '#d32f2f' },
  actionText: { color: 'white', fontWeight: '600', fontSize: 12 },
  modalOverlay: {
    flex: 1,
    backgroundColor: 'rgba(0,0,0,0.5)',
    justifyContent: 'center',
    padding: 20,
  },
  modalCard: {
    backgroundColor: 'white',
    borderRadius: 8,
    padding: 20,
    elevation: 5,
  },
  modalTitle: { fontSize: 18, fontWeight: '700', color: '#004a99', marginBottom: 14 },
  label: { fontSize: 13, fontWeight: '600', color: '#333', marginBottom: 6 },
  input: {
    borderWidth: 1,
    borderColor: '#ddd',
    borderRadius: 5,
    paddingHorizontal: 12,
    paddingVertical: 10,
    fontSize: 14,
    color: '#333',
    backgroundColor: '#f9f9f9',
    marginBottom: 12,
  },
  modalButtons: { flexDirection: 'row', gap: 10, marginTop: 6 },
  modalBtn: {
    flex: 1,
    paddingVertical: 12,
    borderRadius: 5,
    alignItems: 'center',
  },
  cancelBtn: { backgroundColor: '#e0e0e0' },
  saveBtn: { backgroundColor: '#004a99' },
  cancelText: { color: '#333', fontWeight: '600' },
  saveText: { color: 'white', fontWeight: '700' },
  restrictedCard: {
    margin: 20,
    padding: 24,
    backgroundColor: 'white',
    borderRadius: 10,
    alignItems: 'center',
    elevation: 2,
  },
  restrictedTitle: {
    marginTop: 12,
    fontSize: 18,
    fontWeight: '700',
    color: '#B91C1C',
  },
  restrictedSubtitle: {
    marginTop: 6,
    fontSize: 14,
    color: '#475569',
    textAlign: 'center',
  },
});
