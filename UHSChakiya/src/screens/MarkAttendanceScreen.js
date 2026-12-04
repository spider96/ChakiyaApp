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
  getClassAttendanceSheet,
  markBulkAttendance,
} from '../services/attendanceService';
import AttendanceStyles from '../style/AttendanceStyles';

const STATUS_OPTIONS = [
  { key: 'PRESENT', label: 'Pre' },
  { key: 'ABSENT', label: 'Abs' },
  { key: 'LEAVE', label: 'Lev' },
  { key: 'LATE', label: 'Lat' },
];

const getTodayISO = () => {
  const d = new Date();
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
};

const formatClassLabel = (cls) =>
  cls ? `Class ${cls.className} - ${cls.section} (${cls.academicYear})` : 'Select a class';

export default function MarkAttendanceScreen({ navigation }) {
  const { user } = useContext(AuthContext);
  const schoolId = getEffectiveSchoolId(user);

  const [selectedClass, setSelectedClass] = useState(null);
  const [selectedDate, setSelectedDate] = useState(getTodayISO());
  const [sheet, setSheet] = useState([]);
  const [attendance, setAttendance] = useState({});
  const [remarksMap, setRemarksMap] = useState({});
  const [hasExistingMarked, setHasExistingMarked] = useState(false);
  const [classes, setClasses] = useState([]);
  const [isLoading, setIsLoading] = useState(false);
  const [isSaving, setIsSaving] = useState(false);
  const [showClassModal, setShowClassModal] = useState(false);

  const loadClasses = useCallback(async () => {
    setIsLoading(true);
    try {
      const classList = await getClasses(schoolId);
      setClasses(Array.isArray(classList) ? classList : []);
    } catch (error) {
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Failed to load classes'
      );
    } finally {
      setIsLoading(false);
    }
  }, [schoolId]);

  useEffect(() => {
    loadClasses();
  }, [loadClasses]);

  const loadSheet = useCallback(async () => {
    if (!selectedClass?.id || !selectedDate) return;
    setIsLoading(true);
    try {
      const rows = await getClassAttendanceSheet(
        schoolId,
        selectedClass.id,
        selectedDate
      );
      const list = Array.isArray(rows) ? rows : [];
      setSheet(list);

      const nextStatus = {};
      const nextRemarks = {};
      let anyMarked = false;
      list.forEach((item) => {
        if (item.marked) anyMarked = true;
        nextStatus[item.studentClassId] = item.status || 'PRESENT';
        nextRemarks[item.studentClassId] = item.remarks || '';
      });
      setHasExistingMarked(anyMarked);
      setAttendance(nextStatus);
      setRemarksMap(nextRemarks);
    } catch (error) {
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Failed to load attendance sheet'
      );
      setSheet([]);
    } finally {
      setIsLoading(false);
    }
  }, [schoolId, selectedClass, selectedDate]);

  useEffect(() => {
    if (selectedClass?.id && selectedDate) {
      loadSheet();
    }
  }, [selectedClass, selectedDate, loadSheet]);

  const updateAttendance = (studentClassId, status) => {
    setAttendance((prev) => ({
      ...prev,
      [studentClassId]: status,
    }));
  };

  const handleMarkAll = (status) => {
    const updated = {};
    sheet.forEach((item) => {
      updated[item.studentClassId] = status;
    });
    setAttendance(updated);
  };

  const validateAndSave = async () => {
    if (!selectedClass?.id) {
      Alert.alert('Validation', 'Please select a class');
      return;
    }
    if (!selectedDate) {
      Alert.alert('Validation', 'Please select a date');
      return;
    }
    if (sheet.length === 0) {
      Alert.alert('Validation', 'No active enrolled students in selected class');
      return;
    }

    setIsSaving(true);
    try {
      const entries = sheet.map((item) => ({
        studentClassId: item.studentClassId,
        studentId: item.studentId,
        attendanceDate: selectedDate,
        status: attendance[item.studentClassId] || 'PRESENT',
        remarks: (remarksMap[item.studentClassId] || '').trim() || null,
      }));

      const result = await markBulkAttendance(
        schoolId,
        selectedClass.id,
        selectedDate,
        entries
      );
      const created = result?.createdCount ?? 0;
      const updated = result?.updatedCount ?? 0;
      Alert.alert(
        'Success',
        `Attendance saved! Created: ${created}, Updated: ${updated}`,
        [{ text: 'OK', onPress: () => navigation.pop() }]
      );
    } catch (error) {
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Failed to mark attendance. Please try again.'
      );
      console.error('Error marking attendance:', error);
    } finally {
      setIsSaving(false);
    }
  };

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

  return (
    <View style={AttendanceStyles.container}>
      <SubHeader title="Mark Attendance" />

      <KeyboardAvoidingView
        behavior={Platform.OS === 'ios' ? 'padding' : 'height'}
        style={AttendanceStyles.scrollContainer}
      >
        <ScrollView
          showsVerticalScrollIndicator={false}
          contentContainerStyle={AttendanceStyles.scrollContentContainer}
        >
          {/* Selection Section */}
          <View style={AttendanceStyles.formCard}>
            <Text style={AttendanceStyles.sectionTitle}>Select Details</Text>

            <View style={AttendanceStyles.fieldGroup}>
              <Text style={AttendanceStyles.label}>Class *</Text>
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
              <Text style={AttendanceStyles.label}>Date *</Text>
              <DatePickerInput
                label="Attendance Date"
                value={selectedDate}
                onChange={setSelectedDate}
                placeholder="YYYY-MM-DD"
              />
            </View>

            {hasExistingMarked && (
              <View
                style={{
                  backgroundColor: '#E3F2FD',
                  padding: 10,
                  borderRadius: 5,
                  marginTop: 4,
                }}
              >
                <Text style={{ fontSize: 12, color: '#0D47A1', fontWeight: '600' }}>
                  Existing attendance loaded for this date. Saving will update records.
                </Text>
              </View>
            )}
          </View>

          {/* Quick Actions */}
          {sheet.length > 0 && (
            <View style={AttendanceStyles.formCard}>
              <Text style={AttendanceStyles.sectionTitle}>Quick Actions</Text>
              <View style={AttendanceStyles.rowContainer}>
                <TouchableOpacity
                  style={[AttendanceStyles.button, { backgroundColor: '#27ae60' }]}
                  onPress={() => handleMarkAll('PRESENT')}
                >
                  <Text style={AttendanceStyles.submitButtonText}>Mark All Present</Text>
                </TouchableOpacity>
                <TouchableOpacity
                  style={[AttendanceStyles.button, { backgroundColor: '#e74c3c' }]}
                  onPress={() => handleMarkAll('ABSENT')}
                >
                  <Text style={AttendanceStyles.submitButtonText}>Mark All Absent</Text>
                </TouchableOpacity>
              </View>
            </View>
          )}

          {/* Students List */}
          {isLoading ? (
            <View style={AttendanceStyles.loadingContainer}>
              <ActivityIndicator size="large" color="#004a99" />
              <Text style={AttendanceStyles.loadingText}>Loading students...</Text>
            </View>
          ) : sheet.length > 0 ? (
            <View style={AttendanceStyles.formCard}>
              <Text style={AttendanceStyles.sectionTitle}>
                Student Attendance ({sheet.length})
              </Text>
              <View style={AttendanceStyles.studentList}>
                {sheet.map((student) => (
                  <View
                    key={student.studentClassId}
                    style={[AttendanceStyles.studentItem, { flexDirection: 'column', alignItems: 'stretch' }]}
                  >
                    <View style={{ flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' }}>
                      <View style={AttendanceStyles.studentInfo}>
                        <Text style={AttendanceStyles.studentName}>
                          {student.rollNumber ? `${student.rollNumber}. ` : ''}
                          {student.studentName}
                        </Text>
                        <Text style={AttendanceStyles.studentRoll}>
                          Roll No: {student.rollNumber || '-'} {student.marked ? '• Marked' : ''}
                        </Text>
                      </View>
                      <View style={AttendanceStyles.statusSelector}>
                        {STATUS_OPTIONS.map((opt) => (
                          <TouchableOpacity
                            key={opt.key}
                            style={[
                              AttendanceStyles.statusButton,
                              attendance[student.studentClassId] === opt.key &&
                                AttendanceStyles.statusButtonActive,
                            ]}
                            onPress={() => updateAttendance(student.studentClassId, opt.key)}
                          >
                            <Text
                              style={[
                                AttendanceStyles.statusButtonText,
                                attendance[student.studentClassId] === opt.key &&
                                  AttendanceStyles.statusButtonTextActive,
                              ]}
                            >
                              {opt.label}
                            </Text>
                          </TouchableOpacity>
                        ))}
                      </View>
                    </View>

                    <TextInput
                      style={{
                        marginTop: 8,
                        borderWidth: 1,
                        borderColor: '#e5e7eb',
                        borderRadius: 4,
                        paddingHorizontal: 10,
                        paddingVertical: 6,
                        fontSize: 12,
                        color: '#333',
                        backgroundColor: '#fafafa',
                      }}
                      placeholder="Optional remarks..."
                      placeholderTextColor="#999"
                      value={remarksMap[student.studentClassId] || ''}
                      onChangeText={(txt) =>
                        setRemarksMap((prev) => ({
                          ...prev,
                          [student.studentClassId]: txt,
                        }))
                      }
                    />
                  </View>
                ))}
              </View>
            </View>
          ) : selectedClass ? (
            <View style={AttendanceStyles.emptyStateContainer}>
              <Text style={AttendanceStyles.emptyStateText}>
                No active enrolled students found in {formatClassLabel(selectedClass)}
              </Text>
            </View>
          ) : (
            <View style={AttendanceStyles.emptyStateContainer}>
              <Text style={AttendanceStyles.emptyStateText}>
                Select a class to view students
              </Text>
            </View>
          )}

          {/* Action Buttons */}
          {sheet.length > 0 && (
            <View style={AttendanceStyles.buttonContainer}>
              <TouchableOpacity
                style={[AttendanceStyles.button, AttendanceStyles.cancelButton]}
                onPress={() => navigation.pop()}
                disabled={isSaving}
              >
                <Text style={AttendanceStyles.cancelButtonText}>Cancel</Text>
              </TouchableOpacity>
              <TouchableOpacity
                style={[AttendanceStyles.button, AttendanceStyles.submitButton]}
                onPress={validateAndSave}
                disabled={isSaving}
              >
                <Text style={AttendanceStyles.submitButtonText}>
                  {isSaving ? 'Saving...' : 'Save Attendance'}
                </Text>
              </TouchableOpacity>
            </View>
          )}
        </ScrollView>
      </KeyboardAvoidingView>

      {/* Class Selection Modal */}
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
    </View>
  );
}
