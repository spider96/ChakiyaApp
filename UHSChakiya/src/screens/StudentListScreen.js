import React, { useState, useMemo, useCallback, useContext } from 'react';
import { useFocusEffect } from '@react-navigation/native';
import {
  View,
  ScrollView,
  Text,
  TextInput,
  TouchableOpacity,
  Alert,
  Modal,
  Image,
  ActivityIndicator,
  RefreshControl,
} from 'react-native';
import StudentListStyles from '../style/StudentListStyles';
import SubHeader from '../components/SubHeader';
import { getImage } from '../services/MediaService';
import useSchoolStudents from '../services/studentService';
import { AuthContext } from '../auth/AuthContext';

export default function StudentListScreen({ navigation }) {
  const { user } = useContext(AuthContext);
  const isAdmin = user?.role === 'ROLE_ADMIN';

  const [statusFilter, setStatusFilter] = useState('ACTIVE'); // ACTIVE | INACTIVE | ALL
  const [filterClass, setFilterClass] = useState('');
  const [searchName, setSearchName] = useState('');
  const [students, setStudents] = useState([]);
  const [modalVisible, setModalVisible] = useState(false);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [selectedStudent, setSelectedStudent] = useState(null);
  const [dispImage, setDispImage] = useState(null);

  const {
    getStudents,
    softDeleteStudent,
    restoreStudent,
    hardDeleteStudent,
  } = useSchoolStudents();

  const loadStudents = useCallback(async () => {
    try {
      const response = await getStudents(statusFilter);
      setStudents(Array.isArray(response) ? response : []);
    } catch (error) {
      console.error('Failed to load students:', error);
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Failed to load students'
      );
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [getStudents, statusFilter]);

  useFocusEffect(
    useCallback(() => {
      loadStudents();
    }, [loadStudents])
  );

  const classes = useMemo(() => {
    return [...new Set(students.map((s) => s.className).filter(Boolean))].sort();
  }, [students]);

  const filteredStudents = useMemo(() => {
    const q = searchName.trim().toLowerCase();
    const clsQ = filterClass.trim().toLowerCase();
    return students.filter((student) => {
      const matchClass =
        !clsQ || (student.className || '').toLowerCase() === clsQ;
      const matchName =
        !q ||
        (student.name || '').toLowerCase().includes(q) ||
        (student.admissionNumber || '').toLowerCase().includes(q);
      return matchClass && matchName;
    });
  }, [students, filterClass, searchName]);

  const handleReset = () => {
    setFilterClass('');
    setSearchName('');
  };

  const handleEdit = (student) => {
    navigation.navigate('EDIT_STUDENT', { student });
  };

  const confirmHardDelete = (student) => {
    Alert.alert(
      'Permanent Delete (Irreversible)',
      `This will permanently erase ${student.name}, their class enrollments, and ALL historical attendance records. Continue?`,
      [
        { text: 'Cancel', style: 'cancel' },
        {
          text: 'Delete Forever',
          style: 'destructive',
          onPress: async () => {
            try {
              await hardDeleteStudent(student.id);
              setStudents((prev) => prev.filter((s) => s.id !== student.id));
              Alert.alert('Success', 'Student permanently deleted.');
            } catch (error) {
              Alert.alert(
                'Error',
                error?.response?.data?.message || 'Permanent delete failed'
              );
            }
          },
        },
      ]
    );
  };

  const handleSoftDelete = (student) => {
    const buttons = [
      { text: 'Cancel', style: 'cancel' },
      {
        text: 'Archive (Soft Delete)',
        onPress: async () => {
          try {
            await softDeleteStudent(student.id);
            Alert.alert('Archived', `${student.name} has been archived. Attendance history is preserved.`);
            loadStudents();
          } catch (error) {
            Alert.alert(
              'Error',
              error?.response?.data?.message || 'Failed to archive student'
            );
          }
        },
      },
    ];

    if (isAdmin) {
      buttons.push({
        text: 'Permanent Delete',
        style: 'destructive',
        onPress: () => confirmHardDelete(student),
      });
    }

    Alert.alert(
      'Remove Student',
      `Choose how to remove ${student.name}:`,
      buttons
    );
  };

  const handleRestore = (student) => {
    Alert.alert(
      'Restore Student',
      `Restore ${student.name} to active status?`,
      [
        { text: 'Cancel', style: 'cancel' },
        {
          text: 'Restore',
          onPress: async () => {
            try {
              await restoreStudent(student.id);
              Alert.alert('Success', `${student.name} restored.`);
              loadStudents();
            } catch (error) {
              Alert.alert(
                'Error',
                error?.response?.data?.message || 'Failed to restore student'
              );
            }
          },
        },
      ]
    );
  };

  const openView = async (student) => {
    setSelectedStudent(student);
    setDispImage(null);
    setModalVisible(true);
    if (student?.image) {
      try {
        const signed = await getImage(student.image);
        setDispImage(signed);
      } catch (err) {
        console.log('Failed to resolve student image:', err?.message);
      }
    }
  };

  const closeModal = () => {
    setModalVisible(false);
    setSelectedStudent(null);
    setDispImage(null);
  };

  return (
    <View style={StudentListStyles.container}>
      <SubHeader title="Students" />

      <ScrollView
        style={StudentListStyles.contentContainer}
        contentContainerStyle={StudentListStyles.scrollContainer}
        showsVerticalScrollIndicator={false}
        refreshControl={
          <RefreshControl
            refreshing={refreshing}
            onRefresh={() => {
              setRefreshing(true);
              loadStudents();
            }}
            colors={['#0A5ED7']}
          />
        }
      >
        {/* Status Filter Tabs (Active / Archived / All) */}
        <View style={{ flexDirection: 'row', gap: 8, marginBottom: 12 }}>
          {[
            { key: 'ACTIVE', label: 'Active' },
            { key: 'INACTIVE', label: 'Archived' },
            { key: 'ALL', label: 'All' },
          ].map((tab) => (
            <TouchableOpacity
              key={tab.key}
              style={{
                flex: 1,
                paddingVertical: 8,
                borderRadius: 6,
                backgroundColor:
                  statusFilter === tab.key ? '#0A5ED7' : '#e5e7eb',
                alignItems: 'center',
              }}
              onPress={() => {
                setLoading(true);
                setStatusFilter(tab.key);
              }}
            >
              <Text
                style={{
                  fontWeight: '700',
                  fontSize: 12,
                  color: statusFilter === tab.key ? 'white' : '#374151',
                }}
              >
                {tab.label}
              </Text>
            </TouchableOpacity>
          ))}
        </View>

        {/* Statistics */}
        <View style={StudentListStyles.statsContainer}>
          <View style={StudentListStyles.statBox}>
            <Text style={StudentListStyles.statNumber}>{students.length}</Text>
            <Text style={StudentListStyles.statLabel}>Total</Text>
          </View>
          <View style={StudentListStyles.statBox}>
            <Text style={StudentListStyles.statNumber}>{classes.length}</Text>
            <Text style={StudentListStyles.statLabel}>Classes</Text>
          </View>
          <View style={StudentListStyles.statBox}>
            <Text style={StudentListStyles.statNumber}>
              {filteredStudents.length}
            </Text>
            <Text style={StudentListStyles.statLabel}>Filtered</Text>
          </View>
        </View>

        {/* Student View Modal */}
        <Modal
          visible={modalVisible}
          transparent
          animationType="fade"
          onRequestClose={closeModal}
        >
          <View style={StudentListStyles.modalOverlay}>
            <View style={StudentListStyles.modalCard}>
              <ScrollView showsVerticalScrollIndicator={false}>
                <View style={StudentListStyles.profileHeader}>
                  <Image
                    source={{ uri: dispImage || 'https://via.placeholder.com/84' }}
                    style={StudentListStyles.profileImage}
                  />
                  <View style={{ flex: 1 }}>
                    <Text style={StudentListStyles.profileName}>
                      {selectedStudent?.name}
                    </Text>
                    <Text style={{ color: '#666', fontSize: 12 }}>
                      {selectedStudent?.className || 'Unassigned'} • Roll{' '}
                      {selectedStudent?.rollNumber || '-'}
                    </Text>
                    <Text
                      style={{
                        fontSize: 11,
                        fontWeight: '700',
                        color: selectedStudent?.active ? '#059669' : '#dc2626',
                        marginTop: 2,
                      }}
                    >
                      {selectedStudent?.active ? 'ACTIVE' : 'ARCHIVED'}
                    </Text>
                  </View>
                </View>

                <View
                  style={{
                    borderBottomWidth: 2,
                    borderBottomColor: '#3d3d3d',
                    paddingBottom: 4,
                    paddingVertical: 16,
                  }}
                >
                  <Text style={{ color: '#007BFF', fontWeight: 'bold', fontSize: 16 }}>
                    Personal Information
                  </Text>
                </View>

                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>Father</Text>
                  <Text style={StudentListStyles.profileValue}>{selectedStudent?.fatherName || '-'}</Text>
                </View>
                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>Mother</Text>
                  <Text style={StudentListStyles.profileValue}>{selectedStudent?.motherName || '-'}</Text>
                </View>
                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>DOB</Text>
                  <Text style={StudentListStyles.profileValue}>{selectedStudent?.dateOfBirth || '-'}</Text>
                </View>
                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>Gender</Text>
                  <Text style={StudentListStyles.profileValue}>{selectedStudent?.gender || '-'}</Text>
                </View>
                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>Aadhaar Provided</Text>
                  <Text style={StudentListStyles.profileValue}>
                    {selectedStudent?.aadhar ? 'Yes' : 'No'}
                  </Text>
                </View>
                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>Aadhaar Number</Text>
                  <Text style={StudentListStyles.profileValue}>{selectedStudent?.aadharNumber || '-'}</Text>
                </View>
                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>Social Category</Text>
                  <Text style={StudentListStyles.profileValue}>{selectedStudent?.socialCategory || '-'}</Text>
                </View>
                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>Religion</Text>
                  <Text style={StudentListStyles.profileValue}>{selectedStudent?.religion || '-'}</Text>
                </View>
                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>Mobile</Text>
                  <Text style={StudentListStyles.profileValue}>{selectedStudent?.mobileNumber || '-'}</Text>
                </View>
                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>Email</Text>
                  <Text style={StudentListStyles.profileValue}>{selectedStudent?.email || '-'}</Text>
                </View>
                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>Address</Text>
                  <Text style={StudentListStyles.profileValue}>{selectedStudent?.studentAddress || '-'}</Text>
                </View>

                <View
                  style={{
                    borderBottomWidth: 2,
                    borderBottomColor: '#3d3d3d',
                    paddingBottom: 4,
                    paddingVertical: 16,
                  }}
                >
                  <Text style={{ color: '#007BFF', fontWeight: 'bold', fontSize: 16 }}>
                    Academic Information
                  </Text>
                </View>

                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>District</Text>
                  <Text style={StudentListStyles.profileValue}>{selectedStudent?.district || '-'}</Text>
                </View>
                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>Block</Text>
                  <Text style={StudentListStyles.profileValue}>{selectedStudent?.block || '-'}</Text>
                </View>
                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>School</Text>
                  <Text style={StudentListStyles.profileValue}>{selectedStudent?.schoolName || '-'}</Text>
                </View>
                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>Session</Text>
                  <Text style={StudentListStyles.profileValue}>{selectedStudent?.academicYear || '-'}</Text>
                </View>
                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>Class</Text>
                  <Text style={StudentListStyles.profileValue}>{selectedStudent?.className || '-'}</Text>
                </View>
                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>Section</Text>
                  <Text style={StudentListStyles.profileValue}>{selectedStudent?.section || '-'}</Text>
                </View>
                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>Roll</Text>
                  <Text style={StudentListStyles.profileValue}>{selectedStudent?.rollNumber || '-'}</Text>
                </View>
                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>Admission Number</Text>
                  <Text style={StudentListStyles.profileValue}>{selectedStudent?.admissionNumber || '-'}</Text>
                </View>
                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>Admission Date</Text>
                  <Text style={StudentListStyles.profileValue}>{selectedStudent?.dateOfAdmission || '-'}</Text>
                </View>

                <View
                  style={{
                    borderBottomWidth: 2,
                    borderBottomColor: '#3d3d3d',
                    paddingBottom: 4,
                    paddingVertical: 16,
                  }}
                >
                  <Text style={{ color: '#007BFF', fontWeight: 'bold', fontSize: 16 }}>
                    Banking Information
                  </Text>
                </View>

                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>Account Number</Text>
                  <Text style={StudentListStyles.profileValue}>{selectedStudent?.accountNo || '-'}</Text>
                </View>
                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>Account Holder Name</Text>
                  <Text style={StudentListStyles.profileValue}>{selectedStudent?.accountHolderName || '-'}</Text>
                </View>
                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>Bank Name</Text>
                  <Text style={StudentListStyles.profileValue}>{selectedStudent?.studentBankName || '-'}</Text>
                </View>
                <View style={StudentListStyles.profileRow}>
                  <Text style={StudentListStyles.profileLabel}>IFSC</Text>
                  <Text style={StudentListStyles.profileValue}>{selectedStudent?.ifsc || '-'}</Text>
                </View>

                <View style={StudentListStyles.modalActions}>
                  <TouchableOpacity style={StudentListStyles.closeButton} onPress={closeModal}>
                    <Text style={StudentListStyles.closeButtonText}>Close</Text>
                  </TouchableOpacity>
                  {selectedStudent?.active ? (
                    <>
                      <TouchableOpacity
                        style={StudentListStyles.editButton}
                        onPress={() => {
                          closeModal();
                          handleEdit(selectedStudent);
                        }}
                      >
                        <Text style={StudentListStyles.editButtonText}>Edit</Text>
                      </TouchableOpacity>
                      <TouchableOpacity
                        style={StudentListStyles.deleteButton}
                        onPress={() => {
                          closeModal();
                          handleSoftDelete(selectedStudent);
                        }}
                      >
                        <Text style={StudentListStyles.deleteButtonText}>Remove</Text>
                      </TouchableOpacity>
                    </>
                  ) : isAdmin ? (
                    <>
                      <TouchableOpacity
                        style={[StudentListStyles.editButton, { backgroundColor: '#10B981' }]}
                        onPress={() => {
                          closeModal();
                          handleRestore(selectedStudent);
                        }}
                      >
                        <Text style={StudentListStyles.editButtonText}>Restore</Text>
                      </TouchableOpacity>
                      <TouchableOpacity
                        style={StudentListStyles.deleteButton}
                        onPress={() => {
                          closeModal();
                          confirmHardDelete(selectedStudent);
                        }}
                      >
                        <Text style={StudentListStyles.deleteButtonText}>Purge</Text>
                      </TouchableOpacity>
                    </>
                  ) : null}
                </View>
              </ScrollView>
            </View>
          </View>
        </Modal>

        {/* Filter Section */}
        <View style={StudentListStyles.filterSection}>
          <Text style={StudentListStyles.filterTitle}>🔍 Filters</Text>

          <View style={StudentListStyles.filterRow}>
            <TextInput
              style={[StudentListStyles.filterInput, { flex: 1 }]}
              placeholder="Search by name or admission no..."
              placeholderTextColor="#999"
              value={searchName}
              onChangeText={setSearchName}
            />
          </View>

          <View style={StudentListStyles.filterRow}>
            <TextInput
              style={[StudentListStyles.filterInput, { flex: 1 }]}
              placeholder="Filter by class"
              placeholderTextColor="#999"
              value={filterClass}
              onChangeText={setFilterClass}
            />
            <TouchableOpacity
              style={StudentListStyles.resetButton}
              onPress={handleReset}
            >
              <Text style={StudentListStyles.resetButtonText}>Reset</Text>
            </TouchableOpacity>
          </View>

          {classes.length > 0 && (
            <View>
              <Text
                style={{
                  fontSize: 11,
                  color: '#666',
                  marginBottom: 8,
                  fontWeight: '500',
                }}
              >
                Quick Select:
              </Text>
              <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: 8 }}>
                {classes.map((cls) => (
                  <TouchableOpacity
                    key={cls}
                    style={{
                      paddingHorizontal: 12,
                      paddingVertical: 6,
                      backgroundColor:
                        filterClass === cls ? '#0A5ED7' : '#f0f0f0',
                      borderRadius: 6,
                    }}
                    onPress={() => setFilterClass(filterClass === cls ? '' : cls)}
                  >
                    <Text
                      style={{
                        fontSize: 11,
                        fontWeight: '600',
                        color: filterClass === cls ? 'white' : '#333',
                      }}
                    >
                      {cls}
                    </Text>
                  </TouchableOpacity>
                ))}
              </View>
            </View>
          )}
        </View>

        {/* Table Section */}
        <View style={StudentListStyles.tableSection}>
          {loading ? (
            <View style={StudentListStyles.emptyState}>
              <ActivityIndicator size="large" color="#0A5ED7" />
            </View>
          ) : filteredStudents.length > 0 ? (
            <ScrollView
              horizontal
              showsHorizontalScrollIndicator={true}
              scrollIndicatorInsets={{ right: 1 }}
              style={StudentListStyles.horizontalScrollContainer}
              nestedScrollEnabled={true}
            >
              <View style={StudentListStyles.tableWrapper}>
                <View style={StudentListStyles.tableHeader}>
                  <View style={[StudentListStyles.headerCell, { width: 120 }]}>
                    <Text style={StudentListStyles.headerCellText}>Name</Text>
                  </View>
                  <View style={[StudentListStyles.headerCell, { width: 80 }]}>
                    <Text style={StudentListStyles.headerCellText}>Class</Text>
                  </View>
                  <View style={[StudentListStyles.headerCell, { width: 80 }]}>
                    <Text style={StudentListStyles.headerCellText}>Section</Text>
                  </View>
                  <View style={[StudentListStyles.headerCell, { width: 60 }]}>
                    <Text style={StudentListStyles.headerCellText}>Roll</Text>
                  </View>
                  <View style={[StudentListStyles.headerCell, { width: 100 }]}>
                    <Text style={StudentListStyles.headerCellText}>Father</Text>
                  </View>
                  <View style={[StudentListStyles.headerCell, { width: 100 }]}>
                    <Text style={StudentListStyles.headerCellText}>DOB</Text>
                  </View>
                  <View style={[StudentListStyles.headerCell, { width: 130 }]}>
                    <Text style={StudentListStyles.headerCellText}>Admission No</Text>
                  </View>
                  <View style={[StudentListStyles.headerCell, { width: 110 }]}>
                    <Text style={StudentListStyles.headerCellText}>Mobile</Text>
                  </View>
                  <View style={[StudentListStyles.headerCell, { width: 165 }]}>
                    <Text style={StudentListStyles.headerCellText}>Action</Text>
                  </View>
                </View>

                {filteredStudents.map((student, index) => (
                  <View
                    key={student.id}
                    style={[
                      StudentListStyles.tableRow,
                      index % 2 === 1 && StudentListStyles.tableRowAlternate,
                    ]}
                  >
                    <View style={[StudentListStyles.tableCell, { width: 120 }]}>
                      <Text
                        style={[
                          StudentListStyles.tableCellText,
                          StudentListStyles.tableCellBold,
                        ]}
                      >
                        {student.name}
                      </Text>
                    </View>
                    <View style={[StudentListStyles.tableCell, { width: 80 }]}>
                      <Text style={StudentListStyles.tableCellText}>
                        {student.className || '-'}
                      </Text>
                    </View>
                    <View style={[StudentListStyles.tableCell, { width: 80 }]}>
                      <Text style={StudentListStyles.tableCellText}>
                        {student.section || '-'}
                      </Text>
                    </View>
                    <View style={[StudentListStyles.tableCell, { width: 60 }]}>
                      <Text style={StudentListStyles.tableCellText}>
                        {student.rollNumber || '-'}
                      </Text>
                    </View>
                    <View style={[StudentListStyles.tableCell, { width: 100 }]}>
                      <Text style={[StudentListStyles.tableCellText, { fontSize: 10 }]}>
                        {student.fatherName ? student.fatherName.split(' ')[0] : '-'}
                      </Text>
                    </View>
                    <View style={[StudentListStyles.tableCell, { width: 100 }]}>
                      <Text style={[StudentListStyles.tableCellText, { fontSize: 10 }]}>
                        {student.dateOfBirth || '-'}
                      </Text>
                    </View>
                    <View style={[StudentListStyles.tableCell, { width: 130 }]}>
                      <Text style={[StudentListStyles.tableCellText, { fontSize: 9 }]}>
                        {student.admissionNumber || '-'}
                      </Text>
                    </View>
                    <View style={[StudentListStyles.tableCell, { width: 110 }]}>
                      <Text style={[StudentListStyles.tableCellText, { fontSize: 9 }]}>
                        {student.mobileNumber || '-'}
                      </Text>
                    </View>

                    <View style={[StudentListStyles.actionCell, { width: 165, marginLeft: 0 }]}>
                      <TouchableOpacity
                        style={StudentListStyles.editButton}
                        onPress={() => openView(student)}
                      >
                        <Text style={StudentListStyles.editButtonText}>View</Text>
                      </TouchableOpacity>
                      {student.active ? (
                        <>
                          <TouchableOpacity
                            style={StudentListStyles.editButton}
                            onPress={() => handleEdit(student)}
                          >
                            <Text style={StudentListStyles.editButtonText}>Edit</Text>
                          </TouchableOpacity>
                          <TouchableOpacity
                            style={StudentListStyles.deleteButton}
                            onPress={() => handleSoftDelete(student)}
                          >
                            <Text style={StudentListStyles.deleteButtonText}>Del</Text>
                          </TouchableOpacity>
                        </>
                      ) : isAdmin ? (
                        <>
                          <TouchableOpacity
                            style={[StudentListStyles.editButton, { backgroundColor: '#10B981' }]}
                            onPress={() => handleRestore(student)}
                          >
                            <Text style={StudentListStyles.editButtonText}>Restore</Text>
                          </TouchableOpacity>
                          <TouchableOpacity
                            style={StudentListStyles.deleteButton}
                            onPress={() => confirmHardDelete(student)}
                          >
                            <Text style={StudentListStyles.deleteButtonText}>Purge</Text>
                          </TouchableOpacity>
                        </>
                      ) : null}
                    </View>
                  </View>
                ))}
              </View>
            </ScrollView>
          ) : (
            <View style={StudentListStyles.emptyState}>
              <Text style={StudentListStyles.emptyStateText}>
                No students found
              </Text>
            </View>
          )}
        </View>
      </ScrollView>
    </View>
  );
}
