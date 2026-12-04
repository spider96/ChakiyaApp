import React, { useState, useEffect, useCallback, useContext, useMemo } from 'react';
import {
  View,
  ScrollView,
  Text,
  TextInput,
  TouchableOpacity,
  ActivityIndicator,
  Alert,
  Modal,
  StyleSheet,
} from 'react-native';
import { X, Search, Award } from 'lucide-react-native';
import SubHeader from '../components/SubHeader';
import DropdownComponent from '../components/Dropdown';
import MarksheetCard from '../components/MarksheetCard';
import { AuthContext } from '../auth/AuthContext';
import { getEffectiveSchoolId } from '../constants/config';
import {
  getExams,
  getExamDetails,
  getClassExamResults,
} from '../services/examService';

export default function ClassResultsScreen({ route }) {
  const initialExamClassId = route?.params?.examClassId || null;
  const { user } = useContext(AuthContext);
  const schoolId = getEffectiveSchoolId(user);

  const [exams, setExams] = useState([]);
  const [selectedExamId, setSelectedExamId] = useState(null);
  const [examDetail, setExamDetail] = useState(null);
  const [selectedExamClassId, setSelectedExamClassId] =
    useState(initialExamClassId);
  const [summary, setSummary] = useState(null);
  const [loading, setLoading] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedMarksheet, setSelectedMarksheet] = useState(null);

  useEffect(() => {
    if (initialExamClassId) return;
    (async () => {
      try {
        const list = await getExams(schoolId);
        setExams(Array.isArray(list) ? list : []);
      } catch (error) {
        Alert.alert(
          'Error',
          error?.response?.data?.message || 'Unable to load exams'
        );
      }
    })();
  }, [schoolId, initialExamClassId]);

  useEffect(() => {
    if (!selectedExamId) {
      setExamDetail(null);
      return;
    }
    (async () => {
      try {
        const detail = await getExamDetails(schoolId, selectedExamId);
        setExamDetail(detail);
      } catch (error) {
        Alert.alert(
          'Error',
          error?.response?.data?.message || 'Unable to load exam classes'
        );
      }
    })();
  }, [schoolId, selectedExamId]);

  const loadResults = useCallback(async () => {
    if (!selectedExamClassId) {
      setSummary(null);
      return;
    }
    setLoading(true);
    try {
      const data = await getClassExamResults(schoolId, selectedExamClassId);
      setSummary(data);
    } catch (error) {
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Unable to load class results'
      );
    } finally {
      setLoading(false);
    }
  }, [schoolId, selectedExamClassId]);

  useEffect(() => {
    loadResults();
  }, [loadResults]);

  const examOptions = useMemo(
    () =>
      exams.map((e) => ({
        label: `${e.name} (${e.academicYear})`,
        value: e.id,
      })),
    [exams]
  );

  const classOptions = useMemo(
    () =>
      (examDetail?.classes || []).map((ec) => ({
        label: `Class ${ec.className} - ${ec.section} (${ec.status})`,
        value: ec.id,
      })),
    [examDetail]
  );

  const filteredResults = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    const list = summary?.results || [];
    if (!q) return list;
    return list.filter(
      (r) =>
        (r.studentName || '').toLowerCase().includes(q) ||
        (r.admissionNumber || '').toLowerCase().includes(q) ||
        (r.rollNumber || '').toLowerCase().includes(q)
    );
  }, [summary, searchQuery]);

  return (
    <View style={styles.screen}>
      <SubHeader title="Class Results Gazette" />

      <ScrollView style={styles.scroll} contentContainerStyle={styles.content}>
        {!initialExamClassId && (
          <View style={styles.selectorCard}>
            <Text style={styles.label}>Select Exam</Text>
            <View style={styles.dropdownWrap}>
              <DropdownComponent
                data={examOptions}
                value={selectedExamId}
                placeholder="Choose Exam"
                onChange={(val) => {
                  setSelectedExamId(val);
                  setSelectedExamClassId(null);
                }}
              />
            </View>

            <Text style={styles.label}>Select Class</Text>
            <DropdownComponent
              data={classOptions}
              value={selectedExamClassId}
              placeholder="Choose Class"
              disable={!selectedExamId}
              onChange={setSelectedExamClassId}
            />
          </View>
        )}

        {loading ? (
          <View style={styles.centerBox}>
            <ActivityIndicator size="large" color="#0B4DA2" />
          </View>
        ) : summary ? (
          <>
            <View style={styles.summaryCard}>
              <Text style={styles.summaryTitle}>
                {summary.examName} — Class {summary.className}-{summary.section}
              </Text>
              <Text style={styles.summarySub}>
                Status: {summary.status} ({summary.academicYear})
              </Text>

              <View style={styles.statsGrid}>
                <StatTile label="Students" value={String(summary.totalStudents)} />
                <StatTile
                  label="Passed"
                  value={`${summary.passedStudents} (${summary.passPercentage}%)`}
                />
                <StatTile label="Highest %" value={`${summary.highestPercentage}%`} />
                <StatTile label="Average %" value={`${summary.averagePercentage}%`} />
              </View>

              {summary.gradeDistribution && (
                <View style={styles.gradeStrip}>
                  {Object.entries(summary.gradeDistribution).map(
                    ([grade, count]) => (
                      <View key={grade} style={styles.gradeChip}>
                        <Text style={styles.gradeChipText}>
                          {grade}: {count}
                        </Text>
                      </View>
                    )
                  )}
                </View>
              )}
            </View>

            <View style={styles.searchBox}>
              <Search size={16} color="#64748B" />
              <TextInput
                style={styles.searchInput}
                placeholder="Search student by name, roll, or admission no"
                placeholderTextColor="#94A3B8"
                value={searchQuery}
                onChangeText={setSearchQuery}
              />
            </View>

            {filteredResults.map((student) => (
              <TouchableOpacity
                key={student.studentId}
                style={styles.studentRow}
                onPress={() => setSelectedMarksheet(student)}
              >
                <View style={{ flex: 1 }}>
                  <Text style={styles.studentName}>
                    {student.rollNumber ? `#${student.rollNumber} ` : ''}
                    {student.studentName}
                  </Text>
                  <Text style={styles.studentSub}>
                    Adm: {student.admissionNumber} • {student.totalObtainedMarks}/
                    {student.totalMaxMarks} ({student.percentage}%)
                  </Text>
                </View>

                <View style={styles.rightMeta}>
                  {student.rankInClass ? (
                    <View style={styles.rankBadge}>
                      <Award size={12} color="#B45309" />
                      <Text style={styles.rankText}>#{student.rankInClass}</Text>
                    </View>
                  ) : null}
                  <View
                    style={[
                      styles.passPill,
                      student.passed ? styles.passBg : styles.failBg,
                    ]}
                  >
                    <Text
                      style={[
                        styles.passPillText,
                        student.passed ? styles.passText : styles.failText,
                      ]}
                    >
                      {student.passed ? student.grade : 'FAIL'}
                    </Text>
                  </View>
                </View>
              </TouchableOpacity>
            ))}
          </>
        ) : null}
      </ScrollView>

      <Modal
        visible={Boolean(selectedMarksheet)}
        transparent
        animationType="slide"
        onRequestClose={() => setSelectedMarksheet(null)}
      >
        <View style={styles.modalBackdrop}>
          <View style={styles.modalSheet}>
            <TouchableOpacity
              style={styles.closeBtn}
              onPress={() => setSelectedMarksheet(null)}
            >
              <X size={20} color="#0F172A" />
            </TouchableOpacity>
            <ScrollView showsVerticalScrollIndicator={false}>
              <MarksheetCard marksheet={selectedMarksheet} />
            </ScrollView>
          </View>
        </View>
      </Modal>
    </View>
  );
}

const StatTile = ({ label, value }) => (
  <View style={styles.statTile}>
    <Text style={styles.statValue}>{value}</Text>
    <Text style={styles.statLabel}>{label}</Text>
  </View>
);

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: '#F8FAFC' },
  scroll: { flex: 1 },
  content: { padding: 14, paddingBottom: 32 },
  selectorCard: {
    backgroundColor: '#fff',
    borderRadius: 10,
    padding: 14,
    marginBottom: 14,
    elevation: 2,
  },
  label: { fontSize: 12, fontWeight: '700', color: '#334155', marginBottom: 4 },
  dropdownWrap: { marginBottom: 10 },
  centerBox: { paddingVertical: 40, alignItems: 'center' },
  summaryCard: {
    backgroundColor: '#fff',
    borderRadius: 10,
    padding: 14,
    marginBottom: 12,
    elevation: 2,
  },
  summaryTitle: { fontSize: 16, fontWeight: '700', color: '#0F172A' },
  summarySub: { fontSize: 12, color: '#64748B', marginTop: 2, marginBottom: 10 },
  statsGrid: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
  statTile: {
    width: '48%',
    backgroundColor: '#F8FAFC',
    padding: 10,
    borderRadius: 8,
    borderWidth: 1,
    borderColor: '#E2E8F0',
  },
  statValue: { fontSize: 15, fontWeight: '700', color: '#0B4DA2' },
  statLabel: { fontSize: 11, color: '#64748B', marginTop: 2 },
  gradeStrip: { flexDirection: 'row', flexWrap: 'wrap', gap: 6, marginTop: 10 },
  gradeChip: {
    backgroundColor: '#EFF6FF',
    paddingHorizontal: 8,
    paddingVertical: 4,
    borderRadius: 6,
  },
  gradeChipText: { fontSize: 11, fontWeight: '700', color: '#1D4ED8' },
  searchBox: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    backgroundColor: '#fff',
    borderRadius: 8,
    paddingHorizontal: 12,
    borderWidth: 1,
    borderColor: '#CBD5E1',
    marginBottom: 12,
  },
  searchInput: { flex: 1, paddingVertical: 10, fontSize: 13, color: '#0F172A' },
  studentRow: {
    backgroundColor: '#fff',
    borderRadius: 10,
    padding: 12,
    marginBottom: 8,
    elevation: 1,
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  studentName: { fontSize: 14, fontWeight: '700', color: '#0F172A' },
  studentSub: { fontSize: 12, color: '#64748B', marginTop: 2 },
  rightMeta: { flexDirection: 'row', alignItems: 'center', gap: 6 },
  rankBadge: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 3,
    backgroundColor: '#FEF3C7',
    paddingHorizontal: 6,
    paddingVertical: 3,
    borderRadius: 10,
  },
  rankText: { fontSize: 11, fontWeight: '700', color: '#92400E' },
  passPill: { paddingHorizontal: 8, paddingVertical: 4, borderRadius: 6 },
  passBg: { backgroundColor: '#DCFCE7' },
  failBg: { backgroundColor: '#FEE2E2' },
  passPillText: { fontSize: 11, fontWeight: '700' },
  passText: { color: '#15803D' },
  failText: { color: '#B91C1C' },
  modalBackdrop: {
    flex: 1,
    backgroundColor: 'rgba(15, 23, 42, 0.55)',
    justifyContent: 'center',
    padding: 14,
  },
  modalSheet: {
    backgroundColor: '#F8FAFC',
    borderRadius: 14,
    padding: 12,
    maxHeight: '90%',
  },
  closeBtn: { alignSelf: 'flex-end', padding: 6, marginBottom: 4 },
});
