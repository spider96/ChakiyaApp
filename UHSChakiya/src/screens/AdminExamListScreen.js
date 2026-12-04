import React, { useState, useCallback, useContext, useMemo } from 'react';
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
import {
  Plus,
  Edit3,
  Trash2,
  Calendar,
  BookOpen,
  ChevronRight,
  Layers,
} from 'lucide-react-native';
import SubHeader from '../components/SubHeader';
import DropdownComponent from '../components/Dropdown';
import DatePickerInput from '../components/DatePickerInput';
import { AuthContext } from '../auth/AuthContext';
import { getEffectiveSchoolId } from '../constants/config';
import {
  getExams,
  createExam,
  updateExam,
  deleteExam,
} from '../services/examService';

const EXAM_TYPES = [
  { label: 'Unit Test', value: 'UNIT_TEST' },
  { label: 'Mid-Term / Half-Yearly', value: 'MID_TERM' },
  { label: 'Final / Annual', value: 'FINAL' },
  { label: 'Practical Exam', value: 'PRACTICAL' },
  { label: 'Other', value: 'OTHER' },
];

const STATUS_FILTERS = ['ALL', 'DRAFT', 'SCHEDULED', 'PUBLISHED'];

const STATUS_COLORS = {
  DRAFT: { bg: '#E2E8F0', text: '#334155' },
  SCHEDULED: { bg: '#DBEAFE', text: '#1D4ED8' },
  PUBLISHED: { bg: '#DCFCE7', text: '#15803D' },
  ARCHIVED: { bg: '#F1F5F9', text: '#64748B' },
};

export default function AdminExamListScreen({ navigation }) {
  const { user } = useContext(AuthContext);
  const schoolId = getEffectiveSchoolId(user);

  const [exams, setExams] = useState([]);
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);

  const [modalVisible, setModalVisible] = useState(false);
  const [editingExam, setEditingExam] = useState(null);
  const [name, setName] = useState('');
  const [examType, setExamType] = useState('MID_TERM');
  const [academicYear, setAcademicYear] = useState('2026-2027');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [description, setDescription] = useState('');
  const [saving, setSaving] = useState(false);

  const loadExams = useCallback(async () => {
    try {
      const data = await getExams(schoolId);
      setExams(Array.isArray(data) ? data : []);
    } catch (error) {
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Failed to load exams'
      );
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [schoolId]);

  useFocusEffect(
    useCallback(() => {
      loadExams();
    }, [loadExams])
  );

  const filteredExams = useMemo(() => {
    if (statusFilter === 'ALL') return exams;
    return exams.filter((e) => e.status === statusFilter);
  }, [exams, statusFilter]);

  const openCreateModal = () => {
    setEditingExam(null);
    setName('');
    setExamType('MID_TERM');
    setAcademicYear('2026-2027');
    setStartDate('');
    setEndDate('');
    setDescription('');
    setModalVisible(true);
  };

  const openEditModal = (exam) => {
    setEditingExam(exam);
    setName(exam.name || '');
    setExamType(exam.examType || 'MID_TERM');
    setAcademicYear(exam.academicYear || '2026-2027');
    setStartDate(exam.startDate || '');
    setEndDate(exam.endDate || '');
    setDescription(exam.description || '');
    setModalVisible(true);
  };

  const handleSave = async () => {
    if (!name.trim() || !academicYear.trim()) {
      Alert.alert('Validation', 'Exam name and academic year are required.');
      return;
    }
    setSaving(true);
    try {
      const payload = {
        name: name.trim(),
        examType,
        academicYear: academicYear.trim(),
        startDate: startDate || null,
        endDate: endDate || null,
        examDate: startDate || null,
        description: description.trim() || null,
      };
      if (editingExam) {
        await updateExam(schoolId, editingExam.id, payload);
      } else {
        await createExam(schoolId, payload);
      }
      setModalVisible(false);
      await loadExams();
    } catch (error) {
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Failed to save exam'
      );
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = (exam) => {
    Alert.alert(
      'Delete Exam',
      `Delete "${exam.name}"? Exams with entered marks or published results cannot be deleted.`,
      [
        { text: 'Cancel', style: 'cancel' },
        {
          text: 'Delete',
          style: 'destructive',
          onPress: async () => {
            try {
              await deleteExam(schoolId, exam.id);
              await loadExams();
            } catch (error) {
              Alert.alert(
                'Cannot Delete',
                error?.response?.data?.message || 'Unable to delete exam'
              );
            }
          },
        },
      ]
    );
  };

  return (
    <View style={styles.screen}>
      <SubHeader title="Exam Management" />

      <ScrollView
        style={styles.scroll}
        contentContainerStyle={styles.scrollContent}
        refreshControl={
          <RefreshControl
            refreshing={refreshing}
            onRefresh={() => {
              setRefreshing(true);
              loadExams();
            }}
          />
        }
      >
        {/* Top Action Bar */}
        <View style={styles.actionBar}>
          <TouchableOpacity
            style={styles.subjectsShortcut}
            onPress={() => navigation.navigate('ManageSubjects')}
          >
            <BookOpen size={15} color="#0B4DA2" />
            <Text style={styles.subjectsShortcutText}>Master Subjects</Text>
          </TouchableOpacity>

          <TouchableOpacity style={styles.createBtn} onPress={openCreateModal}>
            <Plus size={16} color="#fff" />
            <Text style={styles.createBtnText}>Create Exam</Text>
          </TouchableOpacity>
        </View>

        {/* Status Filters */}
        <ScrollView
          horizontal
          showsHorizontalScrollIndicator={false}
          contentContainerStyle={styles.filterRow}
        >
          {STATUS_FILTERS.map((st) => (
            <TouchableOpacity
              key={st}
              style={[
                styles.filterChip,
                statusFilter === st && styles.filterChipActive,
              ]}
              onPress={() => setStatusFilter(st)}
            >
              <Text
                style={[
                  styles.filterText,
                  statusFilter === st && styles.filterTextActive,
                ]}
              >
                {st}
              </Text>
            </TouchableOpacity>
          ))}
        </ScrollView>

        {loading ? (
          <View style={styles.centerBox}>
            <ActivityIndicator size="large" color="#0B4DA2" />
          </View>
        ) : filteredExams.length === 0 ? (
          <View style={styles.emptyCard}>
            <Layers size={36} color="#94A3B8" />
            <Text style={styles.emptyTitle}>No Exams Found</Text>
            <Text style={styles.emptySub}>
              Tap "Create Exam" to set up an examination, then assign classes and subjects.
            </Text>
          </View>
        ) : (
          filteredExams.map((exam) => {
            const colors = STATUS_COLORS[exam.status] || STATUS_COLORS.DRAFT;
            return (
              <TouchableOpacity
                key={exam.id}
                style={styles.examCard}
                activeOpacity={0.8}
                onPress={() =>
                  navigation.navigate('AdminExamDetail', { examId: exam.id })
                }
              >
                <View style={styles.examHeader}>
                  <View style={styles.examTitleWrap}>
                    <Text style={styles.examName}>{exam.name}</Text>
                    <Text style={styles.examMeta}>
                      {exam.examType?.replace('_', ' ')} • {exam.academicYear}
                    </Text>
                  </View>
                  <View
                    style={[styles.statusBadge, { backgroundColor: colors.bg }]}
                  >
                    <Text style={[styles.statusText, { color: colors.text }]}>
                      {exam.status}
                    </Text>
                  </View>
                </View>

                {(exam.startDate || exam.endDate) && (
                  <View style={styles.dateRow}>
                    <Calendar size={13} color="#64748B" />
                    <Text style={styles.dateText}>
                      {exam.startDate || 'TBD'} → {exam.endDate || 'TBD'}
                    </Text>
                  </View>
                )}

                <View style={styles.examFooter}>
                  <Text style={styles.classCountText}>
                    Classes Assigned: {exam.classCount || 0} (Published:{' '}
                    {exam.publishedClassCount || 0})
                  </Text>
                  <View style={styles.footerActions}>
                    <TouchableOpacity
                      style={styles.smallIconBtn}
                      onPress={() => openEditModal(exam)}
                    >
                      <Edit3 size={15} color="#0B4DA2" />
                    </TouchableOpacity>
                    <TouchableOpacity
                      style={styles.smallIconBtn}
                      onPress={() => handleDelete(exam)}
                    >
                      <Trash2 size={15} color="#DC2626" />
                    </TouchableOpacity>
                    <ChevronRight size={18} color="#64748B" />
                  </View>
                </View>
              </TouchableOpacity>
            );
          })
        )}
      </ScrollView>

      {/* Create / Edit Exam Modal */}
      <Modal
        visible={modalVisible}
        transparent
        animationType="slide"
        onRequestClose={() => !saving && setModalVisible(false)}
      >
        <View style={styles.modalBackdrop}>
          <View style={styles.modalCard}>
            <ScrollView showsVerticalScrollIndicator={false}>
              <Text style={styles.modalTitle}>
                {editingExam ? 'Edit Exam' : 'Create New Exam'}
              </Text>

              <Text style={styles.label}>Exam Name *</Text>
              <TextInput
                style={styles.input}
                placeholder="e.g., Half-Yearly Examination 2026"
                placeholderTextColor="#94A3B8"
                value={name}
                onChangeText={setName}
              />

              <Text style={styles.label}>Exam Type *</Text>
              <View style={styles.dropdownWrap}>
                <DropdownComponent
                  data={EXAM_TYPES}
                  value={examType}
                  onChange={setExamType}
                  placeholder="Select Exam Type"
                />
              </View>

              <Text style={styles.label}>Academic Year *</Text>
              <TextInput
                style={styles.input}
                placeholder="e.g., 2026-2027"
                placeholderTextColor="#94A3B8"
                value={academicYear}
                onChangeText={setAcademicYear}
              />

              <Text style={styles.label}>Start Date</Text>
              <View style={styles.pickerWrap}>
                <DatePickerInput
                  value={startDate}
                  onChange={setStartDate}
                  placeholder="Select Start Date"
                  maximumDate={null}
                />
              </View>

              <Text style={styles.label}>End Date</Text>
              <View style={styles.pickerWrap}>
                <DatePickerInput
                  value={endDate}
                  onChange={setEndDate}
                  placeholder="Select End Date"
                  maximumDate={null}
                />
              </View>

              <Text style={styles.label}>Description (Optional)</Text>
              <TextInput
                style={[styles.input, styles.textArea]}
                placeholder="Instructions or notes"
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
                    <Text style={styles.saveText}>
                      {editingExam ? 'Update' : 'Create'}
                    </Text>
                  )}
                </TouchableOpacity>
              </View>
            </ScrollView>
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
  actionBar: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 12,
  },
  subjectsShortcut: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    backgroundColor: '#EFF6FF',
    borderWidth: 1,
    borderColor: '#BFDBFE',
    paddingHorizontal: 12,
    paddingVertical: 8,
    borderRadius: 8,
  },
  subjectsShortcutText: { color: '#0B4DA2', fontWeight: '700', fontSize: 13 },
  createBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    backgroundColor: '#0B4DA2',
    paddingHorizontal: 14,
    paddingVertical: 9,
    borderRadius: 8,
  },
  createBtnText: { color: '#fff', fontWeight: '700', fontSize: 13 },
  filterRow: { gap: 8, marginBottom: 14 },
  filterChip: {
    paddingHorizontal: 12,
    paddingVertical: 6,
    borderRadius: 16,
    backgroundColor: '#E2E8F0',
  },
  filterChipActive: { backgroundColor: '#0B4DA2' },
  filterText: { fontSize: 12, fontWeight: '700', color: '#334155' },
  filterTextActive: { color: '#fff' },
  centerBox: { paddingVertical: 40, alignItems: 'center' },
  emptyCard: {
    backgroundColor: '#fff',
    borderRadius: 10,
    padding: 28,
    alignItems: 'center',
    elevation: 1,
  },
  emptyTitle: { marginTop: 10, fontSize: 16, fontWeight: '700', color: '#1E293B' },
  emptySub: { marginTop: 6, fontSize: 13, color: '#64748B', textAlign: 'center' },
  examCard: {
    backgroundColor: '#fff',
    borderRadius: 10,
    padding: 14,
    marginBottom: 12,
    elevation: 2,
  },
  examHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'flex-start',
  },
  examTitleWrap: { flex: 1, paddingRight: 10 },
  examName: { fontSize: 16, fontWeight: '700', color: '#0F172A' },
  examMeta: { marginTop: 3, fontSize: 12, color: '#64748B', fontWeight: '600' },
  statusBadge: { paddingHorizontal: 8, paddingVertical: 3, borderRadius: 6 },
  statusText: { fontSize: 11, fontWeight: '700' },
  dateRow: { flexDirection: 'row', alignItems: 'center', gap: 5, marginTop: 8 },
  dateText: { fontSize: 12, color: '#475569' },
  examFooter: {
    marginTop: 12,
    paddingTop: 10,
    borderTopWidth: 1,
    borderTopColor: '#F1F5F9',
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  classCountText: { fontSize: 12, fontWeight: '600', color: '#334155' },
  footerActions: { flexDirection: 'row', alignItems: 'center', gap: 8 },
  smallIconBtn: { padding: 5, borderRadius: 6, backgroundColor: '#F8FAFC' },
  modalBackdrop: {
    flex: 1,
    backgroundColor: 'rgba(15, 23, 42, 0.5)',
    justifyContent: 'center',
    padding: 16,
  },
  modalCard: {
    backgroundColor: '#fff',
    borderRadius: 12,
    padding: 16,
    maxHeight: '88%',
  },
  modalTitle: { fontSize: 18, fontWeight: '700', color: '#0F172A', marginBottom: 14 },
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
  dropdownWrap: { marginBottom: 12 },
  pickerWrap: { marginBottom: 12 },
  textArea: { minHeight: 68, textAlignVertical: 'top' },
  modalActions: { flexDirection: 'row', justifyContent: 'flex-end', gap: 10, marginTop: 6 },
  cancelBtn: { paddingHorizontal: 14, paddingVertical: 10, borderRadius: 8, backgroundColor: '#F1F5F9' },
  cancelText: { color: '#475569', fontWeight: '600' },
  saveBtn: {
    paddingHorizontal: 18,
    paddingVertical: 10,
    borderRadius: 8,
    backgroundColor: '#0B4DA2',
    minWidth: 90,
    alignItems: 'center',
  },
  saveText: { color: '#fff', fontWeight: '700' },
  disabledBtn: { opacity: 0.6 },
});
