import React, { useState, useEffect, useCallback, useContext } from 'react';
import {
  View,
  ScrollView,
  Text,
  TextInput,
  TouchableOpacity,
  KeyboardAvoidingView,
  Platform,
  Alert,
  ActivityIndicator,
  Modal,
  FlatList,
} from 'react-native';
import SubHeader from '../components/SubHeader';
import DatePickerInput from '../components/DatePickerInput';
import { AuthContext } from '../auth/AuthContext';
import { getEffectiveSchoolId } from '../constants/config';
import {
  getClasses,
  getStudentsBySchool,
  getClassAttendance,
  getStudentAttendance,
  getStudentAttendanceSummary,
  updateAttendanceRecord,
  deleteAttendanceRecord,
} from '../services/attendanceService';
import AttendanceStyles from '../style/AttendanceStyles';

const toISODate = (date) => {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
};

const getMonthStartISO = () => {
  const d = new Date();
  return toISODate(new Date(d.getFullYear(), d.getMonth(), 1));
};

const formatClassLabel = (cls) =>
  cls ? `Class ${cls.className} - ${cls.section} (${cls.academicYear})` : 'Select a class';

export default function ViewAttendanceScreen({ navigation }) {
  const { user } = useContext(AuthContext);
  const schoolId = getEffectiveSchoolId(user);
  const isAdmin = user?.role === 'ROLE_ADMIN';
  const canEdit = isAdmin || user?.role === 'ROLE_TEACHER';

  const [filterType, setFilterType] = useState('class'); // class | student
  const [selectedClass, setSelectedClass] = useState(null);
  const [classDate, setClassDate] = useState(toISODate(new Date()));
  const [selectedStudent, setSelectedStudent] = useState(null);
  const [studentSearch, setStudentSearch] = useState('');
  const [startDate, setStartDate] = useState(getMonthStartISO());
  const [endDate, setEndDate] = useState(toISODate(new Date()));

  const [students, setStudents] = useState([]);
  const [classes, setClasses] = useState([]);
  const [attendance, setAttendance] = useState([]);
  const [studentSummary, setStudentSummary] = useState(null);
  const [hasSearched, setHasSearched] = useState(false);
  const [isLoading, setIsLoading] = useState(false);
  const [showClassModal, setShowClassModal] = useState(false);
  const [showStudentModal, setShowStudentModal] = useState(false);

  const loadInitial = useCallback(async () => {
    try {
      const [classList, studentList] = await Promise.all([
        getClasses(schoolId),
        getStudentsBySchool(schoolId),
      ]);
      setClasses(Array.isArray(classList) ? classList : []);
      setStudents(Array.isArray(studentList) ? studentList : []);
    } catch (error) {
      console.error('Failed to load filters:', error);
    }
  }, [schoolId]);

  useEffect(() => {
    loadInitial();
  }, [loadInitial]);

  const loadClassAttendance = async () => {
    if (!selectedClass?.id) {
      Alert.alert('Validation', 'Please select a class');
      return;
    }

    setIsLoading(true);
    setHasSearched(true);
    setStudentSummary(null);
    try {
      const records = await getClassAttendance(
        schoolId,
        selectedClass.id,
        classDate
      );
      setAttendance(Array.isArray(records) ? records : []);
    } catch (error) {
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Failed to load class attendance'
      );
    } finally {
      setIsLoading(false);
    }
  };

  const loadStudentAttendance = async () => {
    if (!selectedStudent?.id) {
      Alert.alert('Validation', 'Please select a student');
      return;
    }

    setIsLoading(true);
    setHasSearched(true);
    try {
      const [records, summary] = await Promise.all([
        getStudentAttendance(schoolId, selectedStudent.id, startDate, endDate),
        getStudentAttendanceSummary(schoolId, selectedStudent.id, startDate, endDate),
      ]);
      setAttendance(Array.isArray(records) ? records : []);
      setStudentSummary(summary);
    } catch (error) {
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Failed to load student attendance'
      );
    } finally {
      setIsLoading(false);
    }
  };

  const handleLoadAttendance = () => {
    if (filterType === 'class') {
      loadClassAttendance();
    } else {
      loadStudentAttendance();
    }
  };

  const handleRecordAction = (record) => {
    if (!canEdit || !record?.id) return;

    const buttons = ['PRESENT', 'ABSENT', 'LEAVE', 'LATE'].map((status) => ({
      text: `Mark ${status}`,
      onPress: async () => {
        try {
          const updated = await updateAttendanceRecord(schoolId, record.id, {
            studentClassId: record.studentClassId,
            attendanceDate: record.attendanceDate,
            status,
            remarks: record.remarks,
          });
          setAttendance((prev) =>
            prev.map((r) => (r.id === record.id ? updated : r))
          );
        } catch (error) {
          Alert.alert(
            'Error',
            error?.response?.data?.message || 'Failed to update attendance'
          );
        }
      },
    }));

    if (isAdmin) {
      buttons.push({
        text: 'Delete Record',
        style: 'destructive',
        onPress: async () => {
          try {
            await deleteAttendanceRecord(schoolId, record.id);
            setAttendance((prev) => prev.filter((r) => r.id !== record.id));
          } catch (error) {
            Alert.alert(
              'Error',
              error?.response?.data?.message || 'Failed to delete record'
            );
          }
        },
      });
    }

    buttons.push({ text: 'Cancel', style: 'cancel' });

    Alert.alert(
      record.studentName || 'Attendance Record',
      `Date: ${record.attendanceDate} • Current: ${record.status}`,
      buttons
    );
  };

  const getStatusStyle = (status) => {
    switch (status) {
      case 'PRESENT':
      case 'LATE':
      case 'HALF_DAY':
        return AttendanceStyles.presentStatus;
      case 'ABSENT':
        return AttendanceStyles.absentStatus;
      case 'LEAVE':
        return AttendanceStyles.leaveStatus;
      default:
        return AttendanceStyles.notMarkedStatus;
    }
  };

  const filteredModalStudents = students.filter((s) => {
    const q = studentSearch.trim().toLowerCase();
    if (!q) return true;
    return (
      (s.name || '').toLowerCase().includes(q) ||
      (s.className || '').toLowerCase().includes(q) ||
      (s.rollNumber || '').toLowerCase().includes(q)
    );
  });

  const renderClassItem = ({ item }) => (
    <TouchableOpacity
      style={AttendanceStyles.statItem}
      onPress={() => {
        setSelectedClass(item);
        setShowClassModal(false);
      }}
    >
      <Text style={AttendanceStyles.statLabel}>{formatClassLabel(item)}</Text>
    </TouchableOpacity>
  );

  const renderStudentItem = ({ item }) => (
    <TouchableOpacity
      style={AttendanceStyles.statItem}
      onPress={() => {
        setSelectedStudent(item);
        setShowStudentModal(false);
      }}
    >
      <View style={{ flex: 1 }}>
        <Text style={AttendanceStyles.statLabel}>{item.name}</Text>
        <Text style={[AttendanceStyles.statLabel, { fontSize: 10, marginTop: 2 }]}>
          {item.className ? `Class ${item.className} - ${item.section}` : 'Unassigned'} • Roll: {item.rollNumber || '-'}
        </Text>
      </View>
    </TouchableOpacity>
  );

  return (
    <View style={AttendanceStyles.container}>
      <SubHeader title="View Attendance" />

      <KeyboardAvoidingView
        behavior={Platform.OS === 'ios' ? 'padding' : 'height'}
        style={AttendanceStyles.scrollContainer}
      >
        <ScrollView
          showsVerticalScrollIndicator={false}
          contentContainerStyle={AttendanceStyles.scrollContentContainer}
        >
          {/* Filter Type Selection */}
          <View style={AttendanceStyles.formCard}>
            <Text style={AttendanceStyles.sectionTitle}>Filter Type</Text>
            <View style={AttendanceStyles.rowContainer}>
              {['class', 'student'].map((type) => (
                <TouchableOpacity
                  key={type}
                  style={[
                    AttendanceStyles.button,
                    filterType === type
                      ? AttendanceStyles.submitButton
                      : AttendanceStyles.cancelButton,
                  ]}
                  onPress={() => {
                    setFilterType(type);
                    setAttendance([]);
                    setStudentSummary(null);
                    setHasSearched(false);
                  }}
                >
                  <Text
                    style={
                      filterType === type
                        ? AttendanceStyles.submitButtonText
                        : AttendanceStyles.cancelButtonText
                    }
                  >
                    {type === 'class' ? 'By Class' : 'By Student'}
                  </Text>
                </TouchableOpacity>
              ))}
            </View>
          </View>

          {/* Class Filter */}
          {filterType === 'class' && (
            <View style={AttendanceStyles.formCard}>
              <Text style={AttendanceStyles.sectionTitle}>Select Class & Date</Text>
              <View style={AttendanceStyles.fieldGroup}>
                <Text style={AttendanceStyles.label}>Class</Text>
                <TouchableOpacity
                  style={AttendanceStyles.classSelector}
                  onPress={() => setShowClassModal(true)}
                >
                  <Text style={AttendanceStyles.classSelectorText}>
                    {formatClassLabel(selectedClass)}
                  </Text>
                </TouchableOpacity>
              </View>
              <View style={AttendanceStyles.fieldGroup}>
                <Text style={AttendanceStyles.label}>Date</Text>
                <DatePickerInput
                  label="Date"
                  value={classDate}
                  onChange={setClassDate}
                  placeholder="YYYY-MM-DD"
                />
              </View>
              <TouchableOpacity
                style={[AttendanceStyles.button, AttendanceStyles.submitButton]}
                onPress={handleLoadAttendance}
              >
                <Text style={AttendanceStyles.submitButtonText}>Load Attendance</Text>
              </TouchableOpacity>
            </View>
          )}

          {/* Student Filter */}
          {filterType === 'student' && (
            <View style={AttendanceStyles.formCard}>
              <Text style={AttendanceStyles.sectionTitle}>Select Student & Range</Text>
              <View style={AttendanceStyles.fieldGroup}>
                <Text style={AttendanceStyles.label}>Student</Text>
                <TouchableOpacity
                  style={AttendanceStyles.classSelector}
                  onPress={() => setShowStudentModal(true)}
                >
                  <Text style={AttendanceStyles.classSelectorText}>
                    {selectedStudent
                      ? `${selectedStudent.name} (${selectedStudent.className || '-'})`
                      : 'Select a student'}
                  </Text>
                </TouchableOpacity>
              </View>

              <View style={AttendanceStyles.rowContainer}>
                <View style={[AttendanceStyles.fieldGroup, { flex: 1 }]}>
                  <Text style={AttendanceStyles.label}>Start Date</Text>
                  <DatePickerInput
                    label="Start Date"
                    value={startDate}
                    onChange={setStartDate}
                    placeholder="YYYY-MM-DD"
                  />
                </View>
                <View style={[AttendanceStyles.fieldGroup, { flex: 1 }]}>
                  <Text style={AttendanceStyles.label}>End Date</Text>
                  <DatePickerInput
                    label="End Date"
                    value={endDate}
                    onChange={setEndDate}
                    placeholder="YYYY-MM-DD"
                  />
                </View>
              </View>

              <TouchableOpacity
                style={[AttendanceStyles.button, AttendanceStyles.submitButton]}
                onPress={handleLoadAttendance}
              >
                <Text style={AttendanceStyles.submitButtonText}>Load Attendance</Text>
              </TouchableOpacity>
            </View>
          )}

          {/* Student Summary Banner */}
          {studentSummary && (
            <View style={AttendanceStyles.formCard}>
              <Text style={AttendanceStyles.sectionTitle}>Summary</Text>
              <View style={AttendanceStyles.summaryGrid}>
                <View style={[AttendanceStyles.summaryCard, AttendanceStyles.summaryCardGreen]}>
                  <Text style={AttendanceStyles.summaryNumber}>{studentSummary.presentCount}</Text>
                  <Text style={AttendanceStyles.summaryLabel}>Present</Text>
                </View>
                <View style={[AttendanceStyles.summaryCard, AttendanceStyles.summaryCardRed]}>
                  <Text style={AttendanceStyles.summaryNumber}>{studentSummary.absentCount}</Text>
                  <Text style={AttendanceStyles.summaryLabel}>Absent</Text>
                </View>
                <View style={[AttendanceStyles.summaryCard, AttendanceStyles.summaryCardOrange]}>
                  <Text style={AttendanceStyles.summaryNumber}>{studentSummary.leaveCount}</Text>
                  <Text style={AttendanceStyles.summaryLabel}>Leave</Text>
                </View>
                <View style={[AttendanceStyles.summaryCard, { borderLeftColor: '#004a99' }]}>
                  <Text style={[AttendanceStyles.summaryNumber, { color: '#004a99' }]}>
                    {studentSummary.attendancePercentage}%
                  </Text>
                  <Text style={AttendanceStyles.summaryLabel}>Overall</Text>
                </View>
              </View>
            </View>
          )}

          {/* Attendance Records */}
          {isLoading ? (
            <View style={AttendanceStyles.loadingContainer}>
              <ActivityIndicator size="large" color="#004a99" />
              <Text style={AttendanceStyles.loadingText}>Loading attendance...</Text>
            </View>
          ) : attendance.length > 0 ? (
            <View style={AttendanceStyles.formCard}>
              <Text style={AttendanceStyles.sectionTitle}>
                Attendance Records ({attendance.length})
              </Text>
              {canEdit && (
                <Text style={{ fontSize: 11, color: '#666', marginBottom: 8 }}>
                  Tap any row to update status{isAdmin ? ' or delete' : ''}.
                </Text>
              )}
              <View style={AttendanceStyles.attendanceTable}>
                <View style={AttendanceStyles.tableHeader}>
                  <Text style={[AttendanceStyles.tableHeaderCell, { flex: 2 }]}>
                    {filterType === 'student' ? 'Date' : 'Student'}
                  </Text>
                  <Text style={AttendanceStyles.tableHeaderCell}>Status</Text>
                </View>
                {attendance.map((record, index) => (
                  <TouchableOpacity
                    key={record.id || index}
                    disabled={!canEdit}
                    onPress={() => handleRecordAction(record)}
                    style={[
                      AttendanceStyles.tableRow,
                      index === attendance.length - 1 && { borderBottomWidth: 0 },
                    ]}
                  >
                    <View style={{ flex: 2 }}>
                      <Text
                        style={[AttendanceStyles.tableCell, { textAlign: 'left', fontWeight: '600' }]}
                      >
                        {filterType === 'student'
                          ? record.attendanceDate
                          : `${record.rollNumber ? `${record.rollNumber}. ` : ''}${record.studentName}`}
                      </Text>
                      {record.remarks ? (
                        <Text style={{ fontSize: 10, color: '#666' }}>
                          {record.remarks}
                        </Text>
                      ) : null}
                    </View>
                    <Text style={[AttendanceStyles.tableCell, getStatusStyle(record.status)]}>
                      {record.status}
                    </Text>
                  </TouchableOpacity>
                ))}
              </View>
            </View>
          ) : (
            <View style={AttendanceStyles.emptyStateContainer}>
              <Text style={AttendanceStyles.emptyStateText}>
                {hasSearched
                  ? 'No attendance records found'
                  : 'Select filters and click "Load Attendance"'}
              </Text>
            </View>
          )}

          <TouchableOpacity
            style={[AttendanceStyles.button, AttendanceStyles.cancelButton, { margin: 16 }]}
            onPress={() => navigation.pop()}
          >
            <Text style={AttendanceStyles.cancelButtonText}>Back</Text>
          </TouchableOpacity>
        </ScrollView>
      </KeyboardAvoidingView>

      {/* Class Modal */}
      <Modal
        transparent
        animationType="slide"
        visible={showClassModal}
        onRequestClose={() => setShowClassModal(false)}
      >
        <View style={AttendanceStyles.modalOverlay}>
          <View style={AttendanceStyles.modalContent}>
            <View style={AttendanceStyles.modalHeader}>
              <Text style={AttendanceStyles.modalTitle}>Select Class</Text>
              <TouchableOpacity
                style={AttendanceStyles.closeButton}
                onPress={() => setShowClassModal(false)}
              >
                <Text style={{ fontSize: 24, color: '#999' }}>✕</Text>
              </TouchableOpacity>
            </View>
            <FlatList
              data={classes}
              renderItem={renderClassItem}
              keyExtractor={(item) => item.id.toString()}
              scrollEnabled={true}
              nestedScrollEnabled={true}
              style={{ maxHeight: 400 }}
            />
          </View>
        </View>
      </Modal>

      {/* Student Modal */}
      <Modal
        transparent
        animationType="slide"
        visible={showStudentModal}
        onRequestClose={() => setShowStudentModal(false)}
      >
        <View style={AttendanceStyles.modalOverlay}>
          <View style={AttendanceStyles.modalContent}>
            <View style={AttendanceStyles.modalHeader}>
              <Text style={AttendanceStyles.modalTitle}>Select Student</Text>
              <TouchableOpacity
                style={AttendanceStyles.closeButton}
                onPress={() => setShowStudentModal(false)}
              >
                <Text style={{ fontSize: 24, color: '#999' }}>✕</Text>
              </TouchableOpacity>
            </View>
            <View style={{ paddingHorizontal: 14, paddingTop: 10 }}>
              <TextInput
                style={AttendanceStyles.input}
                placeholder="Search student by name or class..."
                placeholderTextColor="#999"
                value={studentSearch}
                onChangeText={setStudentSearch}
              />
            </View>
            <FlatList
              data={filteredModalStudents}
              renderItem={renderStudentItem}
              keyExtractor={(item) => item.id.toString()}
              scrollEnabled={true}
              nestedScrollEnabled={true}
              style={{ maxHeight: 360 }}
            />
          </View>
        </View>
      </Modal>
    </View>
  );
}
