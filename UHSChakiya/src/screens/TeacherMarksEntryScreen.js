import React, { useState, useEffect, useCallback, useContext, useMemo } from 'react';
import {
  View,
  ScrollView,
  Text,
  TextInput,
  TouchableOpacity,
  ActivityIndicator,
  Alert,
  KeyboardAvoidingView,
  Platform,
  StyleSheet,
} from 'react-native';
import { Save, Send, Lock } from 'lucide-react-native';
import SubHeader from '../components/SubHeader';
import DropdownComponent from '../components/Dropdown';
import { AuthContext } from '../auth/AuthContext';
import { getEffectiveSchoolId } from '../constants/config';
import {
  getExams,
  getExamDetails,
  getExamMarksSheet,
  saveBulkExamMarks,
} from '../services/examService';

const ATTENDANCE_CHIPS = [
  { key: 'PRESENT', label: 'Present' },
  { key: 'ABSENT', label: 'AB' },
  { key: 'EXEMPT', label: 'EX' },
];

export default function TeacherMarksEntryScreen({ route }) {
  const initialParams = route?.params || {};
  const { user } = useContext(AuthContext);
  const schoolId = getEffectiveSchoolId(user);

  const [exams, setExams] = useState([]);
  const [selectedExamId, setSelectedExamId] = useState(
    initialParams.examId || null
  );
  const [examDetail, setExamDetail] = useState(null);
  const [selectedExamClassId, setSelectedExamClassId] = useState(
    initialParams.examClassId || null
  );
  const [selectedSubjectId, setSelectedSubjectId] = useState(
    initialParams.examSubjectId || null
  );

  const [sheet, setSheet] = useState(null);
  const [entriesState, setEntriesState] = useState({});
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);

  const loadExams = useCallback(async () => {
    try {
      const list = await getExams(schoolId);
      setExams(Array.isArray(list) ? list : []);
    } catch (error) {
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Unable to load exams'
      );
    }
  }, [schoolId]);

  useEffect(() => {
    loadExams();
  }, [loadExams]);

  useEffect(() => {
    if (!selectedExamId) {
      setExamDetail(null);
      return;
    }
    let mounted = true;
    (async () => {
      try {
        const detail = await getExamDetails(schoolId, selectedExamId);
        if (mounted) setExamDetail(detail);
      } catch (error) {
        if (mounted) {
          Alert.alert(
            'Error',
            error?.response?.data?.message || 'Unable to load exam classes'
          );
        }
      }
    })();
    return () => {
      mounted = false;
    };
  }, [schoolId, selectedExamId]);

  const loadSheet = useCallback(async () => {
    if (!selectedSubjectId) {
      setSheet(null);
      setEntriesState({});
      return;
    }
    setLoading(true);
    try {
      const data = await getExamMarksSheet(schoolId, selectedSubjectId);
      setSheet(data);
      const initial = {};
      (data?.students || []).forEach((st) => {
        initial[st.studentClassId] = {
          attendanceStatus: st.attendanceStatus || 'PRESENT',
          theoryMarks:
            st.theoryMarks !== null && st.theoryMarks !== undefined
              ? String(st.theoryMarks)
              : '',
          practicalMarks:
            st.practicalMarks !== null && st.practicalMarks !== undefined
              ? String(st.practicalMarks)
              : '',
          remarks: st.remarks || '',
        };
      });
      setEntriesState(initial);
    } catch (error) {
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Unable to load student marks sheet'
      );
    } finally {
      setLoading(false);
    }
  }, [schoolId, selectedSubjectId]);

  useEffect(() => {
    loadSheet();
  }, [loadSheet]);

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

  const selectedExamClass = useMemo(
    () =>
      (examDetail?.classes || []).find((ec) => ec.id === selectedExamClassId) ||
      null,
    [examDetail, selectedExamClassId]
  );

  const subjectOptions = useMemo(
    () =>
      (selectedExamClass?.subjects || []).map((s) => ({
        label: `${s.subjectName} [${s.marksStatus}]`,
        value: s.id,
      })),
    [selectedExamClass]
  );

  const isLocked =
    sheet?.marksStatus === 'LOCKED' ||
    sheet?.examClassStatus === 'PUBLISHED';

  const hasPractical = Number(sheet?.practicalMaxMarks || 0) > 0;
  const hasTheory = Number(sheet?.theoryMaxMarks || 0) > 0;

  const updateRow = (studentClassId, patch) => {
    setEntriesState((prev) => ({
      ...prev,
      [studentClassId]: {
        ...(prev[studentClassId] || {
          attendanceStatus: 'PRESENT',
          theoryMarks: '',
          practicalMarks: '',
          remarks: '',
        }),
        ...patch,
      },
    }));
  };

  const validateAndBuildEntries = (action) => {
    const students = sheet?.students || [];
    const payloadEntries = [];
    const theoryMax = Number(sheet?.theoryMaxMarks || 0);
    const practicalMax = Number(sheet?.practicalMaxMarks || 0);

    for (const st of students) {
      const row = entriesState[st.studentClassId] || {};
      const status = row.attendanceStatus || 'PRESENT';

      if (status !== 'PRESENT') {
        payloadEntries.push({
          studentClassId: st.studentClassId,
          attendanceStatus: status,
          theoryMarks: null,
          practicalMarks: null,
          remarks: row.remarks?.trim() || null,
        });
        continue;
      }

      const tBlank = row.theoryMarks === '' || row.theoryMarks === undefined;
      const pBlank =
        row.practicalMarks === '' || row.practicalMarks === undefined;

      if (action === 'DRAFT' && tBlank && pBlank) {
        continue;
      }

      const tVal = hasTheory ? (tBlank ? NaN : Number(row.theoryMarks)) : 0;
      const pVal = hasPractical ? (pBlank ? NaN : Number(row.practicalMarks)) : 0;

      if (hasTheory && (Number.isNaN(tVal) || tVal < 0 || tVal > theoryMax)) {
        Alert.alert(
          'Invalid Theory Marks',
          `${st.studentName} (Roll ${st.rollNumber || '-'}): Theory marks must be between 0 and ${theoryMax}.`
        );
        return null;
      }
      if (
        hasPractical &&
        (Number.isNaN(pVal) || pVal < 0 || pVal > practicalMax)
      ) {
        Alert.alert(
          'Invalid Practical Marks',
          `${st.studentName} (Roll ${st.rollNumber || '-'}): Practical marks must be between 0 and ${practicalMax}.`
        );
        return null;
      }

      payloadEntries.push({
        studentClassId: st.studentClassId,
        attendanceStatus: 'PRESENT',
        theoryMarks: tVal,
        practicalMarks: pVal,
        remarks: row.remarks?.trim() || null,
      });
    }

    if (payloadEntries.length === 0) {
      Alert.alert('Nothing to Save', 'Enter at least one student mark first.');
      return null;
    }

    return payloadEntries;
  };

  const handleSave = async (action) => {
    if (!sheet || saving || isLocked) return;
    const entries = validateAndBuildEntries(action);
    if (!entries) return;

    setSaving(true);
    try {
      const res = await saveBulkExamMarks(
        schoolId,
        selectedSubjectId,
        action,
        entries
      );
      await loadSheet();
      Alert.alert(
        action === 'SUBMIT' ? 'Marks Submitted' : 'Draft Saved',
        `${res.enteredCount}/${res.totalStudents} students saved. Status: ${res.marksStatus}`
      );
    } catch (error) {
      Alert.alert(
        'Save Failed',
        error?.response?.data?.message || 'Unable to save marks'
      );
    } finally {
      setSaving(false);
    }
  };

  return (
    <KeyboardAvoidingView
      style={styles.screen}
      behavior={Platform.OS === 'ios' ? 'padding' : undefined}
    >
      <SubHeader title="Upload Exam Marks" />

      <ScrollView style={styles.scroll} contentContainerStyle={styles.content}>
        {/* Step Selectors */}
        <View style={styles.selectorCard}>
          <Text style={styles.label}>1. Select Exam</Text>
          <View style={styles.dropdownWrap}>
            <DropdownComponent
              data={examOptions}
              value={selectedExamId}
              placeholder="Choose Exam"
              onChange={(val) => {
                setSelectedExamId(val);
                setSelectedExamClassId(null);
                setSelectedSubjectId(null);
              }}
            />
          </View>

          <Text style={styles.label}>2. Select Class</Text>
          <View style={styles.dropdownWrap}>
            <DropdownComponent
              data={classOptions}
              value={selectedExamClassId}
              placeholder="Choose Class"
              disable={!selectedExamId}
              onChange={(val) => {
                setSelectedExamClassId(val);
                setSelectedSubjectId(null);
              }}
            />
          </View>

          <Text style={styles.label}>3. Select Subject</Text>
          <DropdownComponent
            data={subjectOptions}
            value={selectedSubjectId}
            placeholder="Choose Subject"
            disable={!selectedExamClassId}
            onChange={(val) => setSelectedSubjectId(val)}
          />
        </View>

        {loading ? (
          <View style={styles.centerBox}>
            <ActivityIndicator size="large" color="#0B4DA2" />
          </View>
        ) : sheet ? (
          <>
            {/* Subject Banner */}
            <View style={styles.infoBanner}>
              <Text style={styles.infoTitle}>
                {sheet.subjectName} — Class {sheet.className}-{sheet.section}
              </Text>
              <Text style={styles.infoSub}>
                Theory Max: {sheet.theoryMaxMarks} | Practical Max:{' '}
                {sheet.practicalMaxMarks} | Total: {sheet.maxMarks} | Pass:{' '}
                {sheet.passingMarks}
              </Text>
              <Text style={styles.infoStatus}>Status: {sheet.marksStatus}</Text>
            </View>

            {isLocked && (
              <View style={styles.lockedBanner}>
                <Lock size={16} color="#B45309" />
                <Text style={styles.lockedText}>
                  Marks are locked/published. Ask Admin to reopen or unpublish before editing.
                </Text>
              </View>
            )}

            {(sheet.students || []).length === 0 ? (
              <View style={styles.emptyCard}>
                <Text style={styles.emptyText}>
                  No active students enrolled in this class.
                </Text>
              </View>
            ) : (
              sheet.students.map((st) => {
                const row = entriesState[st.studentClassId] || {
                  attendanceStatus: 'PRESENT',
                  theoryMarks: '',
                  practicalMarks: '',
                };
                const isPresent = row.attendanceStatus === 'PRESENT';
                const tNum = Number(row.theoryMarks || 0);
                const pNum = Number(row.practicalMarks || 0);
                const liveTotal = isPresent
                  ? (Number.isNaN(tNum) ? 0 : tNum) +
                    (Number.isNaN(pNum) ? 0 : pNum)
                  : 0;
                const passingNum = Number(sheet.passingMarks || 0);
                const hasAnyInput =
                  row.theoryMarks !== '' || row.practicalMarks !== '';
                const isPassing = isPresent && hasAnyInput && liveTotal >= passingNum;

                return (
                  <View key={st.studentClassId} style={styles.studentCard}>
                    <View style={styles.studentTopRow}>
                      <View style={{ flex: 1 }}>
                        <Text style={styles.studentName}>
                          {st.rollNumber ? `#${st.rollNumber} ` : ''}
                          {st.studentName}
                        </Text>
                        <Text style={styles.admText}>
                          Adm: {st.admissionNumber || 'N/A'}
                        </Text>
                      </View>
                      {isPresent && hasAnyInput && (
                        <View
                          style={[
                            styles.totalBadge,
                            isPassing ? styles.passBg : styles.failBg,
                          ]}
                        >
                          <Text
                            style={[
                              styles.totalText,
                              isPassing ? styles.passText : styles.failText,
                            ]}
                          >
                            Total: {liveTotal} ({isPassing ? 'PASS' : 'FAIL'})
                          </Text>
                        </View>
                      )}
                    </View>

                    {/* Attendance Status Chips */}
                    <View style={styles.chipRow}>
                      {ATTENDANCE_CHIPS.map((chip) => {
                        const active = row.attendanceStatus === chip.key;
                        return (
                          <TouchableOpacity
                            key={chip.key}
                            disabled={isLocked}
                            style={[
                              styles.chip,
                              active && styles.chipActive,
                              isLocked && styles.disabledChip,
                            ]}
                            onPress={() =>
                              updateRow(st.studentClassId, {
                                attendanceStatus: chip.key,
                              })
                            }
                          >
                            <Text
                              style={[
                                styles.chipText,
                                active && styles.chipTextActive,
                              ]}
                            >
                              {chip.label}
                            </Text>
                          </TouchableOpacity>
                        );
                      })}
                    </View>

                    {isPresent && (
                      <View style={styles.inputsRow}>
                        {hasTheory && (
                          <View style={styles.inputCol}>
                            <Text style={styles.inputLabel}>
                              Theory (/{sheet.theoryMaxMarks})
                            </Text>
                            <TextInput
                              style={[
                                styles.marksInput,
                                isLocked && styles.disabledInput,
                              ]}
                              editable={!isLocked}
                              keyboardType="numeric"
                              placeholder="0"
                              value={row.theoryMarks}
                              onChangeText={(val) =>
                                updateRow(st.studentClassId, {
                                  theoryMarks: val,
                                })
                              }
                            />
                          </View>
                        )}
                        {hasPractical && (
                          <View style={styles.inputCol}>
                            <Text style={styles.inputLabel}>
                              Practical (/{sheet.practicalMaxMarks})
                            </Text>
                            <TextInput
                              style={[
                                styles.marksInput,
                                isLocked && styles.disabledInput,
                              ]}
                              editable={!isLocked}
                              keyboardType="numeric"
                              placeholder="0"
                              value={row.practicalMarks}
                              onChangeText={(val) =>
                                updateRow(st.studentClassId, {
                                  practicalMarks: val,
                                })
                              }
                            />
                          </View>
                        )}
                      </View>
                    )}
                  </View>
                );
              })
            )}
          </>
        ) : null}
      </ScrollView>

      {sheet && !isLocked && (sheet.students || []).length > 0 && (
        <View style={styles.footerBar}>
          <TouchableOpacity
            style={[styles.draftBtn, saving && styles.disabledBtn]}
            disabled={saving}
            onPress={() => handleSave('DRAFT')}
          >
            <Save size={16} color="#0B4DA2" />
            <Text style={styles.draftText}>Save Draft</Text>
          </TouchableOpacity>

          <TouchableOpacity
            style={[styles.submitBtn, saving && styles.disabledBtn]}
            disabled={saving}
            onPress={() => handleSave('SUBMIT')}
          >
            {saving ? (
              <ActivityIndicator size="small" color="#fff" />
            ) : (
              <>
                <Send size={16} color="#fff" />
                <Text style={styles.submitText}>Submit Marks</Text>
              </>
            )}
          </TouchableOpacity>
        </View>
      )}
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: '#F8FAFC' },
  scroll: { flex: 1 },
  content: { padding: 14, paddingBottom: 90 },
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
  infoBanner: {
    backgroundColor: '#0B4DA2',
    borderRadius: 10,
    padding: 14,
    marginBottom: 12,
  },
  infoTitle: { color: '#fff', fontSize: 16, fontWeight: '700' },
  infoSub: { color: '#DBEAFE', fontSize: 12, marginTop: 4 },
  infoStatus: { color: '#FDE68A', fontSize: 12, fontWeight: '700', marginTop: 4 },
  lockedBanner: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    backgroundColor: '#FEF3C7',
    padding: 12,
    borderRadius: 8,
    marginBottom: 12,
  },
  lockedText: { flex: 1, fontSize: 12, color: '#92400E', fontWeight: '600' },
  emptyCard: { backgroundColor: '#fff', borderRadius: 10, padding: 20, alignItems: 'center' },
  emptyText: { color: '#64748B', fontSize: 13 },
  studentCard: {
    backgroundColor: '#fff',
    borderRadius: 10,
    padding: 12,
    marginBottom: 10,
    elevation: 1,
    borderWidth: 1,
    borderColor: '#E2E8F0',
  },
  studentTopRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 8,
  },
  studentName: { fontSize: 15, fontWeight: '700', color: '#0F172A' },
  admText: { fontSize: 12, color: '#64748B' },
  totalBadge: { paddingHorizontal: 8, paddingVertical: 4, borderRadius: 6 },
  passBg: { backgroundColor: '#DCFCE7' },
  failBg: { backgroundColor: '#FEE2E2' },
  totalText: { fontSize: 11, fontWeight: '700' },
  passText: { color: '#15803D' },
  failText: { color: '#B91C1C' },
  chipRow: { flexDirection: 'row', gap: 8, marginBottom: 8 },
  chip: {
    paddingHorizontal: 10,
    paddingVertical: 5,
    borderRadius: 16,
    backgroundColor: '#F1F5F9',
    borderWidth: 1,
    borderColor: '#CBD5E1',
  },
  chipActive: { backgroundColor: '#0B4DA2', borderColor: '#0B4DA2' },
  disabledChip: { opacity: 0.6 },
  chipText: { fontSize: 12, fontWeight: '600', color: '#334155' },
  chipTextActive: { color: '#fff' },
  inputsRow: { flexDirection: 'row', gap: 10 },
  inputCol: { flex: 1 },
  inputLabel: { fontSize: 11, fontWeight: '600', color: '#475569', marginBottom: 3 },
  marksInput: {
    borderWidth: 1,
    borderColor: '#CBD5E1',
    borderRadius: 8,
    paddingHorizontal: 10,
    paddingVertical: 8,
    fontSize: 14,
    fontWeight: '700',
    color: '#0F172A',
    backgroundColor: '#F8FAFC',
  },
  disabledInput: { backgroundColor: '#E2E8F0', color: '#64748B' },
  footerBar: {
    flexDirection: 'row',
    gap: 10,
    padding: 12,
    backgroundColor: '#fff',
    borderTopWidth: 1,
    borderTopColor: '#E2E8F0',
  },
  draftBtn: {
    flex: 1,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 6,
    paddingVertical: 12,
    borderRadius: 8,
    borderWidth: 1,
    borderColor: '#0B4DA2',
    backgroundColor: '#EFF6FF',
  },
  draftText: { color: '#0B4DA2', fontWeight: '700', fontSize: 14 },
  submitBtn: {
    flex: 1,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 6,
    paddingVertical: 12,
    borderRadius: 8,
    backgroundColor: '#16A34A',
  },
  submitText: { color: '#fff', fontWeight: '700', fontSize: 14 },
  disabledBtn: { opacity: 0.6 },
});
