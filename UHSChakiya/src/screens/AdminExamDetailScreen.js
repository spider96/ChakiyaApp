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
  Trash2,
  Edit3,
  CheckCircle2,
  Send,
  BarChart3,
  RotateCcw,
  BookOpen,
  ClipboardCheck,
  XCircle,
} from 'lucide-react-native';
import SubHeader from '../components/SubHeader';
import DropdownComponent from '../components/Dropdown';
import DatePickerInput from '../components/DatePickerInput';
import { AuthContext } from '../auth/AuthContext';
import { getEffectiveSchoolId } from '../constants/config';
import useSchoolClasses from '../services/classService';
import { getSubjects } from '../services/subjectService';
import {
  getExamDetails,
  assignClassesToExam,
  removeExamClass,
  addExamSubject,
  updateExamSubject,
  deleteExamSubject,
  getExamClassReadiness,
  publishExamClass,
  unpublishExamClass,
  reopenExamSubjectMarks,
} from '../services/examService';

export default function AdminExamDetailScreen({ route, navigation }) {
  const { examId } = route.params;
  const { user } = useContext(AuthContext);
  const schoolId = getEffectiveSchoolId(user);
  const { getAllSchoolClasses } = useSchoolClasses();

  const [exam, setExam] = useState(null);
  const [schoolClasses, setSchoolClasses] = useState([]);
  const [masterSubjects, setMasterSubjects] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);

  // Assign Classes Modal
  const [assignModalVisible, setAssignModalVisible] = useState(false);
  const [selectedClassIds, setSelectedClassIds] = useState([]);
  const [assigning, setAssigning] = useState(false);

  // Add / Edit Subject Modal
  const [subjectModalVisible, setSubjectModalVisible] = useState(false);
  const [targetExamClass, setTargetExamClass] = useState(null);
  const [editingExamSubject, setEditingExamSubject] = useState(null);
  const [subjectId, setSubjectId] = useState(null);
  const [theoryMax, setTheoryMax] = useState('70');
  const [practicalMax, setPracticalMax] = useState('30');
  const [passingMarks, setPassingMarks] = useState('33');
  const [theoryPass, setTheoryPass] = useState('');
  const [practicalPass, setPracticalPass] = useState('');
  const [examDate, setExamDate] = useState('');
  const [startTime, setStartTime] = useState('');
  const [endTime, setEndTime] = useState('');
  const [savingSubject, setSavingSubject] = useState(false);

  // Publish Readiness Modal
  const [readinessModalVisible, setReadinessModalVisible] = useState(false);
  const [readinessData, setReadinessData] = useState(null);
  const [publishing, setPublishing] = useState(false);

  const loadData = useCallback(async () => {
    try {
      const [examResp, classList, subjectList] = await Promise.all([
        getExamDetails(schoolId, examId),
        getAllSchoolClasses(),
        getSubjects(schoolId, true),
      ]);
      setExam(examResp);
      setSchoolClasses(Array.isArray(classList) ? classList : []);
      setMasterSubjects(Array.isArray(subjectList) ? subjectList : []);
    } catch (error) {
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Failed to load exam details'
      );
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [schoolId, examId, getAllSchoolClasses]);

  useFocusEffect(
    useCallback(() => {
      loadData();
    }, [loadData])
  );

  const assignedSchoolClassIds = useMemo(() => {
    const ids = new Set();
    (exam?.classes || []).forEach((ec) => ids.add(ec.schoolClassId));
    return ids;
  }, [exam]);

  const unassignedActiveClasses = useMemo(
    () =>
      schoolClasses.filter(
        (c) => c.active !== false && !assignedSchoolClassIds.has(c.id)
      ),
    [schoolClasses, assignedSchoolClassIds]
  );

  const subjectDropdownOptions = useMemo(
    () =>
      masterSubjects.map((s) => ({
        label: s.code ? `${s.name} (${s.code})` : s.name,
        value: s.id,
      })),
    [masterSubjects]
  );

  const computedMaxTotal = useMemo(() => {
    const t = parseFloat(theoryMax) || 0;
    const p = parseFloat(practicalMax) || 0;
    return (t + p).toFixed(0);
  }, [theoryMax, practicalMax]);

  const openAssignClasses = () => {
    setSelectedClassIds([]);
    setAssignModalVisible(true);
  };

  const toggleClassId = (id) => {
    setSelectedClassIds((prev) =>
      prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]
    );
  };

  const handleAssignClasses = async () => {
    if (selectedClassIds.length === 0) {
      Alert.alert('Select Classes', 'Pick at least one class to assign.');
      return;
    }
    setAssigning(true);
    try {
      await assignClassesToExam(schoolId, examId, selectedClassIds);
      setAssignModalVisible(false);
      await loadData();
    } catch (error) {
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Failed to assign classes'
      );
    } finally {
      setAssigning(false);
    }
  };

  const handleRemoveClass = (ec) => {
    Alert.alert(
      'Remove Class',
      `Remove Class ${ec.className}-${ec.section} from this exam?`,
      [
        { text: 'Cancel', style: 'cancel' },
        {
          text: 'Remove',
          style: 'destructive',
          onPress: async () => {
            try {
              await removeExamClass(schoolId, examId, ec.id);
              await loadData();
            } catch (error) {
              Alert.alert(
                'Cannot Remove',
                error?.response?.data?.message || 'Failed to remove class'
              );
            }
          },
        },
      ]
    );
  };

  const openAddSubjectModal = (ec) => {
    if (masterSubjects.length === 0) {
      Alert.alert(
        'No Master Subjects',
        'Create subjects in Master Subjects first before assigning them to a class.',
        [
          { text: 'Cancel', style: 'cancel' },
          {
            text: 'Go to Master Subjects',
            onPress: () => navigation.navigate('ManageSubjects'),
          },
        ]
      );
      return;
    }
    setTargetExamClass(ec);
    setEditingExamSubject(null);
    setSubjectId(null);
    setTheoryMax('100');
    setPracticalMax('0');
    setPassingMarks('33');
    setTheoryPass('');
    setPracticalPass('');
    setExamDate(exam?.startDate || '');
    setStartTime('');
    setEndTime('');
    setSubjectModalVisible(true);
  };

  const openEditSubjectModal = (ec, subj) => {
    setTargetExamClass(ec);
    setEditingExamSubject(subj);
    setSubjectId(subj.subjectId);
    setTheoryMax(String(subj.theoryMaxMarks ?? 0));
    setPracticalMax(String(subj.practicalMaxMarks ?? 0));
    setPassingMarks(String(subj.passingMarks ?? 33));
    setTheoryPass(
      subj.theoryPassingMarks !== null && subj.theoryPassingMarks !== undefined
        ? String(subj.theoryPassingMarks)
        : ''
    );
    setPracticalPass(
      subj.practicalPassingMarks !== null &&
        subj.practicalPassingMarks !== undefined
        ? String(subj.practicalPassingMarks)
        : ''
    );
    setExamDate(subj.examDate || '');
    setStartTime(subj.startTime ? String(subj.startTime).slice(0, 5) : '');
    setEndTime(subj.endTime ? String(subj.endTime).slice(0, 5) : '');
    setSubjectModalVisible(true);
  };

  const handleSaveSubject = async () => {
    if (!subjectId) {
      Alert.alert('Validation', 'Please select a subject from the dropdown.');
      return;
    }
    const payload = {
      subjectId,
      theoryMaxMarks: Number(theoryMax || 0),
      practicalMaxMarks: Number(practicalMax || 0),
      passingMarks: Number(passingMarks || 0),
      theoryPassingMarks: theoryPass.trim() ? Number(theoryPass) : null,
      practicalPassingMarks: practicalPass.trim()
        ? Number(practicalPass)
        : null,
      examDate: examDate || null,
      startTime: startTime.trim() ? `${startTime.trim()}:00` : null,
      endTime: endTime.trim() ? `${endTime.trim()}:00` : null,
    };

    setSavingSubject(true);
    try {
      if (editingExamSubject) {
        await updateExamSubject(schoolId, editingExamSubject.id, payload);
      } else {
        await addExamSubject(schoolId, targetExamClass.id, payload);
      }
      setSubjectModalVisible(false);
      await loadData();
    } catch (error) {
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Failed to save exam subject'
      );
    } finally {
      setSavingSubject(false);
    }
  };

  const handleDeleteSubject = (subj) => {
    Alert.alert('Remove Subject', `Remove "${subj.subjectName}"?`, [
      { text: 'Cancel', style: 'cancel' },
      {
        text: 'Remove',
        style: 'destructive',
        onPress: async () => {
          try {
            await deleteExamSubject(schoolId, subj.id);
            await loadData();
          } catch (error) {
            Alert.alert(
              'Error',
              error?.response?.data?.message || 'Failed to remove subject'
            );
          }
        },
      },
    ]);
  };

  const openPublishReview = async (ec) => {
    try {
      const readiness = await getExamClassReadiness(schoolId, ec.id);
      setReadinessData(readiness);
      setReadinessModalVisible(true);
    } catch (error) {
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Unable to check publish readiness'
      );
    }
  };

  const handleReopenSubject = async (examSubjectId) => {
    try {
      await reopenExamSubjectMarks(schoolId, examSubjectId);
      if (readinessData?.examClassId) {
        const updated = await getExamClassReadiness(
          schoolId,
          readinessData.examClassId
        );
        setReadinessData(updated);
      }
      await loadData();
    } catch (error) {
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Failed to reopen subject'
      );
    }
  };

  const handlePublishClass = async () => {
    if (!readinessData?.examClassId || publishing) return;
    setPublishing(true);
    try {
      await publishExamClass(schoolId, readinessData.examClassId);
      setReadinessModalVisible(false);
      await loadData();
      Alert.alert(
        'Published',
        'Results are now live on the Student/Guest Results Portal.'
      );
    } catch (error) {
      Alert.alert(
        'Cannot Publish',
        error?.response?.data?.message || 'Failed to publish results'
      );
    } finally {
      setPublishing(false);
    }
  };

  const handleUnpublishClass = (ec) => {
    Alert.alert(
      'Unpublish Results',
      `Hide Class ${ec.className}-${ec.section} results from the portal so marks can be corrected?`,
      [
        { text: 'Cancel', style: 'cancel' },
        {
          text: 'Unpublish',
          style: 'destructive',
          onPress: async () => {
            try {
              await unpublishExamClass(schoolId, ec.id);
              await loadData();
            } catch (error) {
              Alert.alert(
                'Error',
                error?.response?.data?.message || 'Failed to unpublish'
              );
            }
          },
        },
      ]
    );
  };

  return (
    <View style={styles.screen}>
      <SubHeader title={exam?.name || 'Exam Setup'} />

      <ScrollView
        style={styles.scroll}
        contentContainerStyle={styles.scrollContent}
        refreshControl={
          <RefreshControl
            refreshing={refreshing}
            onRefresh={() => {
              setRefreshing(true);
              loadData();
            }}
          />
        }
      >
        {loading || !exam ? (
          <View style={styles.centerBox}>
            <ActivityIndicator size="large" color="#0B4DA2" />
          </View>
        ) : (
          <>
            <View style={styles.summaryCard}>
              <View style={styles.summaryHeader}>
                <View style={{ flex: 1 }}>
                  <Text style={styles.examTitle}>{exam.name}</Text>
                  <Text style={styles.examSub}>
                    {exam.examType?.replace('_', ' ')} • {exam.academicYear}
                  </Text>
                </View>
                <View style={styles.examStatusBadge}>
                  <Text style={styles.examStatusText}>{exam.status}</Text>
                </View>
              </View>
              {Boolean(exam.description) && (
                <Text style={styles.descText}>{exam.description}</Text>
              )}
            </View>

            <View style={styles.sectionHeader}>
              <Text style={styles.sectionTitle}>
                Assigned Classes ({exam.classes?.length || 0})
              </Text>
              <TouchableOpacity
                style={styles.assignBtn}
                onPress={openAssignClasses}
              >
                <Plus size={15} color="#fff" />
                <Text style={styles.assignBtnText}>Assign Class</Text>
              </TouchableOpacity>
            </View>

            {(exam.classes || []).length === 0 ? (
              <View style={styles.emptyCard}>
                <Text style={styles.emptyText}>
                  No classes assigned yet. Tap "Assign Class" to link classes and configure subjects.
                </Text>
              </View>
            ) : (
              exam.classes.map((ec) => {
                const isPublished = ec.status === 'PUBLISHED';
                return (
                  <View key={ec.id} style={styles.classCard}>
                    <View style={styles.classHeader}>
                      <View>
                        <Text style={styles.classTitle}>
                          Class {ec.className} - {ec.section}
                        </Text>
                        <Text style={styles.classMeta}>
                          {ec.subjectCount} Subjects • Total Max Marks:{' '}
                          {ec.totalMaxMarks ?? 0}
                        </Text>
                      </View>
                      <View
                        style={[
                          styles.classStatusBadge,
                          isPublished ? styles.pubBg : styles.openBg,
                        ]}
                      >
                        <Text
                          style={[
                            styles.classStatusText,
                            isPublished ? styles.pubText : styles.openText,
                          ]}
                        >
                          {ec.status}
                        </Text>
                      </View>
                    </View>

                    {/* Subjects List */}
                    {(ec.subjects || []).map((subj) => (
                      <View key={subj.id} style={styles.subjectRow}>
                        <View style={{ flex: 1 }}>
                          <Text style={styles.subjectName}>
                            {subj.subjectName}
                            {subj.subjectCode ? ` (${subj.subjectCode})` : ''}
                          </Text>
                          <Text style={styles.subjectMeta}>
                            Th: {subj.theoryMaxMarks} + Pr:{' '}
                            {subj.practicalMaxMarks} = {subj.maxMarks} | Pass:{' '}
                            {subj.passingMarks}
                          </Text>
                          <Text style={styles.subjectProgress}>
                            Marks: {subj.enteredCount}/{subj.totalStudents} •{' '}
                            {subj.marksStatus}
                          </Text>
                        </View>

                        <View style={styles.subjectActions}>
                          <TouchableOpacity
                            style={styles.marksShortcutBtn}
                            onPress={() =>
                              navigation
                                .getParent()
                                ?.navigate('ACADEMIC_REPORT', {
                                  screen: 'TEACHER_MARKS_ENTRY',
                                  params: {
                                    examId: exam.id,
                                    examClassId: ec.id,
                                    examSubjectId: subj.id,
                                  },
                                })
                            }
                          >
                            <ClipboardCheck size={14} color="#0B4DA2" />
                          </TouchableOpacity>
                          {!isPublished && (
                            <>
                              <TouchableOpacity
                                style={styles.smallBtn}
                                onPress={() => openEditSubjectModal(ec, subj)}
                              >
                                <Edit3 size={14} color="#475569" />
                              </TouchableOpacity>
                              <TouchableOpacity
                                style={styles.smallBtn}
                                onPress={() => handleDeleteSubject(subj)}
                              >
                                <Trash2 size={14} color="#DC2626" />
                              </TouchableOpacity>
                            </>
                          )}
                        </View>
                      </View>
                    ))}

                    <View style={styles.classActions}>
                      {!isPublished && (
                        <TouchableOpacity
                          style={styles.outlineBtn}
                          onPress={() => openAddSubjectModal(ec)}
                        >
                          <BookOpen size={14} color="#0B4DA2" />
                          <Text style={styles.outlineBtnText}>Add Subject</Text>
                        </TouchableOpacity>
                      )}

                      <TouchableOpacity
                        style={styles.outlineBtn}
                        onPress={() =>
                          navigation.navigate('ClassResults', {
                            examClassId: ec.id,
                          })
                        }
                      >
                        <BarChart3 size={14} color="#4F46E5" />
                        <Text
                          style={[styles.outlineBtnText, { color: '#4F46E5' }]}
                        >
                          Results
                        </Text>
                      </TouchableOpacity>

                      {isPublished ? (
                        <TouchableOpacity
                          style={styles.unpublishBtn}
                          onPress={() => handleUnpublishClass(ec)}
                        >
                          <RotateCcw size={14} color="#B45309" />
                          <Text style={styles.unpublishText}>Unpublish</Text>
                        </TouchableOpacity>
                      ) : (
                        <>
                          <TouchableOpacity
                            style={styles.publishBtn}
                            onPress={() => openPublishReview(ec)}
                          >
                            <Send size={14} color="#fff" />
                            <Text style={styles.publishBtnText}>Publish</Text>
                          </TouchableOpacity>
                          <TouchableOpacity
                            style={styles.removeClassBtn}
                            onPress={() => handleRemoveClass(ec)}
                          >
                            <Trash2 size={14} color="#DC2626" />
                          </TouchableOpacity>
                        </>
                      )}
                    </View>
                  </View>
                );
              })
            )}
          </>
        )}
      </ScrollView>

      {/* Assign Classes Modal */}
      <Modal
        visible={assignModalVisible}
        transparent
        animationType="fade"
        onRequestClose={() => !assigning && setAssignModalVisible(false)}
      >
        <View style={styles.modalBackdrop}>
          <View style={styles.modalCard}>
            <Text style={styles.modalTitle}>Assign Classes to Exam</Text>
            {unassignedActiveClasses.length === 0 ? (
              <Text style={styles.emptyText}>
                All active school classes are already assigned to this exam.
              </Text>
            ) : (
              <ScrollView style={{ maxHeight: 280 }}>
                {unassignedActiveClasses.map((cls) => {
                  const checked = selectedClassIds.includes(cls.id);
                  return (
                    <TouchableOpacity
                      key={cls.id}
                      style={[
                        styles.classPickRow,
                        checked && styles.classPickSelected,
                      ]}
                      onPress={() => toggleClassId(cls.id)}
                    >
                      <Text style={styles.classPickText}>
                        Class {cls.className} - {cls.section} ({cls.academicYear})
                      </Text>
                      {checked && <CheckCircle2 size={18} color="#0B4DA2" />}
                    </TouchableOpacity>
                  );
                })}
              </ScrollView>
            )}
            <View style={styles.modalActions}>
              <TouchableOpacity
                style={styles.cancelBtn}
                onPress={() => setAssignModalVisible(false)}
              >
                <Text style={styles.cancelText}>Cancel</Text>
              </TouchableOpacity>
              {unassignedActiveClasses.length > 0 && (
                <TouchableOpacity
                  style={styles.saveBtn}
                  disabled={assigning}
                  onPress={handleAssignClasses}
                >
                  {assigning ? (
                    <ActivityIndicator size="small" color="#fff" />
                  ) : (
                    <Text style={styles.saveText}>Assign</Text>
                  )}
                </TouchableOpacity>
              )}
            </View>
          </View>
        </View>
      </Modal>

      {/* Add / Edit Subject Modal */}
      <Modal
        visible={subjectModalVisible}
        transparent
        animationType="slide"
        onRequestClose={() => !savingSubject && setSubjectModalVisible(false)}
      >
        <View style={styles.modalBackdrop}>
          <View style={styles.modalCard}>
            <ScrollView showsVerticalScrollIndicator={false}>
              <Text style={styles.modalTitle}>
                {editingExamSubject ? 'Edit Exam Subject' : 'Assign Subject'}
              </Text>

              <Text style={styles.label}>Master Subject *</Text>
              <View style={styles.dropdownWrap}>
                <DropdownComponent
                  data={subjectDropdownOptions}
                  value={subjectId}
                  onChange={setSubjectId}
                  placeholder="Select Subject"
                />
              </View>

              <View style={styles.rowTwo}>
                <View style={styles.colHalf}>
                  <Text style={styles.label}>Theory Max Marks *</Text>
                  <TextInput
                    style={styles.input}
                    keyboardType="numeric"
                    value={theoryMax}
                    onChangeText={setTheoryMax}
                    placeholder="e.g. 70"
                  />
                </View>
                <View style={styles.colHalf}>
                  <Text style={styles.label}>Practical Max Marks *</Text>
                  <TextInput
                    style={styles.input}
                    keyboardType="numeric"
                    value={practicalMax}
                    onChangeText={setPracticalMax}
                    placeholder="0 if none"
                  />
                </View>
              </View>

              <View style={styles.rowTwo}>
                <View style={styles.colHalf}>
                  <Text style={styles.label}>Total Max</Text>
                  <View style={styles.readonlyBox}>
                    <Text style={styles.readonlyText}>{computedMaxTotal}</Text>
                  </View>
                </View>
                <View style={styles.colHalf}>
                  <Text style={styles.label}>Passing Marks *</Text>
                  <TextInput
                    style={styles.input}
                    keyboardType="numeric"
                    value={passingMarks}
                    onChangeText={setPassingMarks}
                    placeholder="e.g. 33"
                  />
                </View>
              </View>

              <View style={styles.rowTwo}>
                <View style={styles.colHalf}>
                  <Text style={styles.label}>Theory Pass (Opt.)</Text>
                  <TextInput
                    style={styles.input}
                    keyboardType="numeric"
                    value={theoryPass}
                    onChangeText={setTheoryPass}
                    placeholder="Optional"
                  />
                </View>
                <View style={styles.colHalf}>
                  <Text style={styles.label}>Practical Pass (Opt.)</Text>
                  <TextInput
                    style={styles.input}
                    keyboardType="numeric"
                    value={practicalPass}
                    onChangeText={setPracticalPass}
                    placeholder="Optional"
                  />
                </View>
              </View>

              <Text style={styles.label}>Exam Date (Optional)</Text>
              <View style={styles.pickerWrap}>
                <DatePickerInput
                  value={examDate}
                  onChange={setExamDate}
                  placeholder="Select Exam Date"
                  maximumDate={null}
                />
              </View>

              <View style={styles.rowTwo}>
                <View style={styles.colHalf}>
                  <Text style={styles.label}>Start Time (HH:MM)</Text>
                  <TextInput
                    style={styles.input}
                    value={startTime}
                    onChangeText={setStartTime}
                    placeholder="10:00"
                  />
                </View>
                <View style={styles.colHalf}>
                  <Text style={styles.label}>End Time (HH:MM)</Text>
                  <TextInput
                    style={styles.input}
                    value={endTime}
                    onChangeText={setEndTime}
                    placeholder="13:00"
                  />
                </View>
              </View>

              <View style={styles.modalActions}>
                <TouchableOpacity
                  style={styles.cancelBtn}
                  onPress={() => setSubjectModalVisible(false)}
                >
                  <Text style={styles.cancelText}>Cancel</Text>
                </TouchableOpacity>
                <TouchableOpacity
                  style={styles.saveBtn}
                  disabled={savingSubject}
                  onPress={handleSaveSubject}
                >
                  {savingSubject ? (
                    <ActivityIndicator size="small" color="#fff" />
                  ) : (
                    <Text style={styles.saveText}>Save Subject</Text>
                  )}
                </TouchableOpacity>
              </View>
            </ScrollView>
          </View>
        </View>
      </Modal>

      {/* Publish Readiness Modal */}
      <Modal
        visible={readinessModalVisible}
        transparent
        animationType="fade"
        onRequestClose={() => !publishing && setReadinessModalVisible(false)}
      >
        <View style={styles.modalBackdrop}>
          <View style={styles.modalCard}>
            <Text style={styles.modalTitle}>
              Publish Review: Class {readinessData?.className}-
              {readinessData?.section}
            </Text>
            <Text style={styles.readinessSub}>
              Enrolled Students: {readinessData?.totalStudents ?? 0}
            </Text>

            <ScrollView style={{ maxHeight: 280 }}>
              {(readinessData?.subjects || []).map((subj) => {
                const complete =
                  subj.enteredCount >= (readinessData?.totalStudents || 0) &&
                  (readinessData?.totalStudents || 0) > 0;
                return (
                  <View key={subj.id} style={styles.readinessRow}>
                    <View style={{ flex: 1 }}>
                      <Text style={styles.readinessSubj}>
                        {subj.subjectName}
                      </Text>
                      <Text style={styles.readinessMeta}>
                        {subj.enteredCount}/{readinessData?.totalStudents} marks
                        entered • {subj.marksStatus}
                      </Text>
                    </View>
                    {subj.marksStatus === 'SUBMITTED' && (
                      <TouchableOpacity
                        style={styles.reopenBtn}
                        onPress={() => handleReopenSubject(subj.id)}
                      >
                        <Text style={styles.reopenText}>Reopen</Text>
                      </TouchableOpacity>
                    )}
                    {complete ? (
                      <CheckCircle2 size={18} color="#16A34A" />
                    ) : (
                      <XCircle size={18} color="#DC2626" />
                    )}
                  </View>
                );
              })}

              {(readinessData?.blockingReasons || []).length > 0 && (
                <View style={styles.blockerBox}>
                  <Text style={styles.blockerTitle}>Pending Items:</Text>
                  {readinessData.blockingReasons.map((reason, idx) => (
                    <Text key={idx} style={styles.blockerText}>
                      • {reason}
                    </Text>
                  ))}
                </View>
              )}
            </ScrollView>

            <View style={styles.modalActions}>
              <TouchableOpacity
                style={styles.cancelBtn}
                onPress={() => setReadinessModalVisible(false)}
              >
                <Text style={styles.cancelText}>Close</Text>
              </TouchableOpacity>
              <TouchableOpacity
                style={[
                  styles.saveBtn,
                  (!readinessData?.readyToPublish || publishing) &&
                    styles.disabledBtn,
                  { backgroundColor: '#16A34A' },
                ]}
                disabled={!readinessData?.readyToPublish || publishing}
                onPress={handlePublishClass}
              >
                {publishing ? (
                  <ActivityIndicator size="small" color="#fff" />
                ) : (
                  <Text style={styles.saveText}>Publish to Portal</Text>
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
  centerBox: { paddingVertical: 50, alignItems: 'center' },
  summaryCard: {
    backgroundColor: '#fff',
    borderRadius: 10,
    padding: 14,
    marginBottom: 14,
    elevation: 2,
  },
  summaryHeader: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'flex-start' },
  examTitle: { fontSize: 18, fontWeight: '700', color: '#0F172A' },
  examSub: { marginTop: 3, fontSize: 13, color: '#64748B', fontWeight: '600' },
  examStatusBadge: {
    backgroundColor: '#DBEAFE',
    paddingHorizontal: 9,
    paddingVertical: 4,
    borderRadius: 6,
  },
  examStatusText: { color: '#1D4ED8', fontSize: 11, fontWeight: '700' },
  descText: { marginTop: 8, fontSize: 13, color: '#475569' },
  sectionHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 10,
  },
  sectionTitle: { fontSize: 16, fontWeight: '700', color: '#0F172A' },
  assignBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
    backgroundColor: '#0B4DA2',
    paddingHorizontal: 12,
    paddingVertical: 8,
    borderRadius: 8,
  },
  assignBtnText: { color: '#fff', fontWeight: '700', fontSize: 12 },
  emptyCard: { backgroundColor: '#fff', borderRadius: 10, padding: 20, alignItems: 'center' },
  emptyText: { fontSize: 13, color: '#64748B', textAlign: 'center' },
  classCard: {
    backgroundColor: '#fff',
    borderRadius: 10,
    padding: 14,
    marginBottom: 14,
    elevation: 2,
  },
  classHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 10,
  },
  classTitle: { fontSize: 16, fontWeight: '700', color: '#0F172A' },
  classMeta: { fontSize: 12, color: '#64748B', marginTop: 2 },
  classStatusBadge: { paddingHorizontal: 8, paddingVertical: 3, borderRadius: 6 },
  pubBg: { backgroundColor: '#DCFCE7' },
  openBg: { backgroundColor: '#FEF3C7' },
  classStatusText: { fontSize: 11, fontWeight: '700' },
  pubText: { color: '#15803D' },
  openText: { color: '#B45309' },
  subjectRow: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#F8FAFC',
    borderRadius: 8,
    padding: 10,
    marginBottom: 8,
    borderWidth: 1,
    borderColor: '#E2E8F0',
  },
  subjectName: { fontSize: 14, fontWeight: '700', color: '#1E293B' },
  subjectMeta: { fontSize: 12, color: '#475569', marginTop: 2 },
  subjectProgress: { fontSize: 11, color: '#0B4DA2', fontWeight: '600', marginTop: 2 },
  subjectActions: { flexDirection: 'row', gap: 6, alignItems: 'center' },
  marksShortcutBtn: { padding: 6, backgroundColor: '#EFF6FF', borderRadius: 6 },
  smallBtn: { padding: 6, backgroundColor: '#fff', borderRadius: 6, borderWidth: 1, borderColor: '#E2E8F0' },
  classActions: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 8,
    marginTop: 6,
    alignItems: 'center',
  },
  outlineBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
    paddingHorizontal: 10,
    paddingVertical: 7,
    borderRadius: 6,
    borderWidth: 1,
    borderColor: '#CBD5E1',
    backgroundColor: '#fff',
  },
  outlineBtnText: { fontSize: 12, fontWeight: '700', color: '#0B4DA2' },
  publishBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
    paddingHorizontal: 12,
    paddingVertical: 7,
    borderRadius: 6,
    backgroundColor: '#16A34A',
  },
  publishBtnText: { fontSize: 12, fontWeight: '700', color: '#fff' },
  unpublishBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
    paddingHorizontal: 10,
    paddingVertical: 7,
    borderRadius: 6,
    backgroundColor: '#FEF3C7',
  },
  unpublishText: { fontSize: 12, fontWeight: '700', color: '#B45309' },
  removeClassBtn: { padding: 7, borderRadius: 6, backgroundColor: '#FEF2F2' },
  modalBackdrop: {
    flex: 1,
    backgroundColor: 'rgba(15, 23, 42, 0.5)',
    justifyContent: 'center',
    padding: 16,
  },
  modalCard: { backgroundColor: '#fff', borderRadius: 12, padding: 16, maxHeight: '88%' },
  modalTitle: { fontSize: 17, fontWeight: '700', color: '#0F172A', marginBottom: 10 },
  classPickRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    padding: 12,
    borderRadius: 8,
    borderWidth: 1,
    borderColor: '#E2E8F0',
    marginBottom: 8,
  },
  classPickSelected: { borderColor: '#0B4DA2', backgroundColor: '#EFF6FF' },
  classPickText: { fontSize: 14, fontWeight: '600', color: '#0F172A' },
  label: { fontSize: 12, fontWeight: '600', color: '#334155', marginBottom: 4 },
  input: {
    borderWidth: 1,
    borderColor: '#CBD5E1',
    borderRadius: 8,
    paddingHorizontal: 10,
    paddingVertical: 9,
    fontSize: 14,
    color: '#0F172A',
    marginBottom: 10,
    backgroundColor: '#F8FAFC',
  },
  dropdownWrap: { marginBottom: 10 },
  pickerWrap: { marginBottom: 10 },
  rowTwo: { flexDirection: 'row', gap: 10 },
  colHalf: { flex: 1 },
  readonlyBox: {
    borderWidth: 1,
    borderColor: '#E2E8F0',
    borderRadius: 8,
    paddingHorizontal: 10,
    paddingVertical: 10,
    backgroundColor: '#E2E8F0',
    marginBottom: 10,
  },
  readonlyText: { fontSize: 14, fontWeight: '700', color: '#334155' },
  modalActions: { flexDirection: 'row', justifyContent: 'flex-end', gap: 10, marginTop: 10 },
  cancelBtn: { paddingHorizontal: 14, paddingVertical: 10, borderRadius: 8, backgroundColor: '#F1F5F9' },
  cancelText: { color: '#475569', fontWeight: '600' },
  saveBtn: {
    paddingHorizontal: 16,
    paddingVertical: 10,
    borderRadius: 8,
    backgroundColor: '#0B4DA2',
    minWidth: 90,
    alignItems: 'center',
  },
  saveText: { color: '#fff', fontWeight: '700' },
  disabledBtn: { opacity: 0.5 },
  readinessSub: { fontSize: 13, color: '#475569', marginBottom: 10, fontWeight: '600' },
  readinessRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    paddingVertical: 8,
    borderBottomWidth: 1,
    borderBottomColor: '#F1F5F9',
  },
  readinessSubj: { fontSize: 14, fontWeight: '700', color: '#0F172A' },
  readinessMeta: { fontSize: 12, color: '#64748B' },
  reopenBtn: { backgroundColor: '#FEF3C7', paddingHorizontal: 8, paddingVertical: 4, borderRadius: 5 },
  reopenText: { fontSize: 11, fontWeight: '700', color: '#B45309' },
  blockerBox: { backgroundColor: '#FEF2F2', padding: 10, borderRadius: 8, marginTop: 10 },
  blockerTitle: { fontSize: 12, fontWeight: '700', color: '#B91C1C', marginBottom: 4 },
  blockerText: { fontSize: 12, color: '#991B1B' },
});
