import React, { useState, useCallback, useContext, useMemo } from 'react';
import {
  View,
  Text,
  ScrollView,
  TextInput,
  TouchableOpacity,
  Image,
  ActivityIndicator,
  RefreshControl,
  Modal,
  StyleSheet,
} from 'react-native';
import { useFocusEffect } from '@react-navigation/native';
import { Search, Users, BookOpen, Calendar, Award, X } from 'lucide-react-native';
import SubHeader from '../components/SubHeader';
import { AuthContext } from '../auth/AuthContext';
import { getEffectiveSchoolId } from '../constants/config';
import {
  getPublicFaculty,
  getInitials,
  formatFacultySubtitle,
} from '../services/facultyService';

const FacultyAvatar = ({ teacher, failedImages, onImageError, size = 56 }) => {
  const hasPhoto = Boolean(teacher?.photoUrl) && !failedImages[teacher.userId];
  const circleStyle = {
    width: size,
    height: size,
    borderRadius: size / 2,
  };

  if (hasPhoto) {
    return (
      <Image
        source={{ uri: teacher.photoUrl }}
        style={[styles.avatarImg, circleStyle]}
        onError={() => onImageError(teacher.userId)}
      />
    );
  }

  return (
    <View style={[styles.avatarFallback, circleStyle]}>
      <Text style={[styles.avatarText, { fontSize: Math.round(size * 0.34) }]}>
        {getInitials(teacher?.name)}
      </Text>
    </View>
  );
};

export default function FacultyScreen({ route }) {
  const { user } = useContext(AuthContext);
  const schoolId = getEffectiveSchoolId(user);
  const initialSelectedId = route?.params?.selectedTeacherId ?? null;

  const [faculty, setFaculty] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [errorMsg, setErrorMsg] = useState(null);
  const [searchQuery, setSearchQuery] = useState('');
  const [failedImages, setFailedImages] = useState({});
  const [selectedTeacher, setSelectedTeacher] = useState(null);

  const loadFaculty = useCallback(async () => {
    try {
      setErrorMsg(null);
      const data = await getPublicFaculty(schoolId);
      const list = Array.isArray(data) ? data : [];
      setFaculty(list);
      if (initialSelectedId) {
        const match = list.find((item) => item.userId === initialSelectedId);
        if (match) {
          setSelectedTeacher(match);
        }
      }
    } catch (error) {
      setErrorMsg(error?.response?.data?.message || 'Unable to load faculty directory.');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [schoolId, initialSelectedId]);

  useFocusEffect(
    useCallback(() => {
      loadFaculty();
    }, [loadFaculty])
  );

  const handleImageError = useCallback((userId) => {
    setFailedImages((prev) => ({ ...prev, [userId]: true }));
  }, []);

  const filteredFaculty = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    if (!q) return faculty;
    return faculty.filter((item) =>
      [
        item.name,
        item.appointedSubject,
        item.classCategory,
        item.teacherType,
        item.natureOfAppointment,
      ]
        .filter(Boolean)
        .some((field) => String(field).toLowerCase().includes(q))
    );
  }, [faculty, searchQuery]);

  return (
    <View style={styles.container}>
      <SubHeader title="Our Faculty" />

      <View style={styles.searchBox}>
        <Search color="#64748B" size={18} />
        <TextInput
          style={styles.searchInput}
          placeholder="Search by name, subject, or class..."
          placeholderTextColor="#94A3B8"
          value={searchQuery}
          onChangeText={setSearchQuery}
        />
      </View>

      <ScrollView
        style={styles.scroll}
        contentContainerStyle={styles.scrollContent}
        refreshControl={
          <RefreshControl
            refreshing={refreshing}
            onRefresh={() => {
              setRefreshing(true);
              loadFaculty();
            }}
            colors={['#004a99']}
          />
        }
      >
        {loading ? (
          <View style={styles.centerBox}>
            <ActivityIndicator size="large" color="#004a99" />
            <Text style={styles.helperText}>Loading faculty directory...</Text>
          </View>
        ) : errorMsg ? (
          <View style={styles.centerBox}>
            <Text style={styles.errorText}>{errorMsg}</Text>
            <TouchableOpacity style={styles.retryBtn} onPress={loadFaculty}>
              <Text style={styles.retryText}>Retry</Text>
            </TouchableOpacity>
          </View>
        ) : filteredFaculty.length === 0 ? (
          <View style={styles.centerBox}>
            <Users color="#94A3B8" size={34} />
            <Text style={styles.helperText}>
              {searchQuery.trim()
                ? 'No faculty members match your search.'
                : 'No faculty members available at the moment.'}
            </Text>
          </View>
        ) : (
          filteredFaculty.map((teacher) => (
            <TouchableOpacity
              key={String(teacher.userId)}
              style={styles.card}
              activeOpacity={0.8}
              onPress={() => setSelectedTeacher(teacher)}
            >
              <FacultyAvatar
                teacher={teacher}
                failedImages={failedImages}
                onImageError={handleImageError}
              />
              <View style={styles.cardBody}>
                <Text style={styles.nameText} numberOfLines={1}>
                  {teacher.name}
                </Text>
                <Text style={styles.subtitleText} numberOfLines={1}>
                  {formatFacultySubtitle(teacher)}
                </Text>
                {(teacher.natureOfAppointment || teacher.teacherType) && (
                  <Text style={styles.metaText} numberOfLines={1}>
                    {[teacher.natureOfAppointment, teacher.teacherType]
                      .filter(Boolean)
                      .join(' • ')}
                  </Text>
                )}
              </View>
            </TouchableOpacity>
          ))
        )}
      </ScrollView>

      <Modal
        visible={Boolean(selectedTeacher)}
        transparent
        animationType="fade"
        onRequestClose={() => setSelectedTeacher(null)}
      >
        <View style={styles.modalOverlay}>
          <View style={styles.modalCard}>
            <TouchableOpacity
              style={styles.closeBtn}
              onPress={() => setSelectedTeacher(null)}
            >
              <X color="#475569" size={20} />
            </TouchableOpacity>

            {selectedTeacher && (
              <>
                <View style={styles.modalHeader}>
                  <FacultyAvatar
                    teacher={selectedTeacher}
                    failedImages={failedImages}
                    onImageError={handleImageError}
                    size={76}
                  />
                  <Text style={styles.modalName}>{selectedTeacher.name}</Text>
                  <Text style={styles.modalSubtitle}>
                    {formatFacultySubtitle(selectedTeacher)}
                  </Text>
                </View>

                <View style={styles.detailRow}>
                  <BookOpen color="#004a99" size={16} />
                  <Text style={styles.detailLabel}>Subject:</Text>
                  <Text style={styles.detailValue}>
                    {selectedTeacher.appointedSubject || 'Not specified'}
                  </Text>
                </View>

                <View style={styles.detailRow}>
                  <Users color="#004a99" size={16} />
                  <Text style={styles.detailLabel}>Class Category:</Text>
                  <Text style={styles.detailValue}>
                    {selectedTeacher.classCategory || 'Not specified'}
                  </Text>
                </View>

                <View style={styles.detailRow}>
                  <Award color="#004a99" size={16} />
                  <Text style={styles.detailLabel}>Appointment:</Text>
                  <Text style={styles.detailValue}>
                    {[selectedTeacher.natureOfAppointment, selectedTeacher.teacherType]
                      .filter(Boolean)
                      .join(' • ') || 'Faculty Member'}
                  </Text>
                </View>

                <View style={styles.detailRow}>
                  <Calendar color="#004a99" size={16} />
                  <Text style={styles.detailLabel}>Joined Service:</Text>
                  <Text style={styles.detailValue}>
                    {selectedTeacher.dateOfJoiningService || 'Not specified'}
                  </Text>
                </View>
              </>
            )}
          </View>
        </View>
      </Modal>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#F8FAFC' },
  searchBox: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: 'white',
    marginHorizontal: 12,
    marginTop: 12,
    marginBottom: 4,
    paddingHorizontal: 12,
    borderRadius: 8,
    borderWidth: 1,
    borderColor: '#E2E8F0',
  },
  searchInput: {
    flex: 1,
    paddingVertical: 10,
    paddingHorizontal: 8,
    fontSize: 14,
    color: '#1E293B',
  },
  scroll: { flex: 1 },
  scrollContent: { padding: 12, paddingBottom: 24 },
  centerBox: { paddingVertical: 60, alignItems: 'center', gap: 10 },
  helperText: { fontSize: 14, color: '#64748B', textAlign: 'center' },
  errorText: { fontSize: 14, color: '#DC2626', textAlign: 'center' },
  retryBtn: {
    marginTop: 4,
    backgroundColor: '#004a99',
    paddingHorizontal: 18,
    paddingVertical: 8,
    borderRadius: 6,
  },
  retryText: { color: 'white', fontWeight: '600' },
  card: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: 'white',
    borderRadius: 8,
    padding: 12,
    marginBottom: 10,
    elevation: 2,
  },
  avatarImg: { backgroundColor: '#E2E8F0', resizeMode: 'cover' },
  avatarFallback: {
    backgroundColor: '#DBEAFE',
    justifyContent: 'center',
    alignItems: 'center',
  },
  avatarText: { color: '#004a99', fontWeight: '700' },
  cardBody: { flex: 1, marginLeft: 12 },
  nameText: { fontSize: 16, fontWeight: '700', color: '#0F172A' },
  subtitleText: { fontSize: 13, fontWeight: '600', color: '#004a99', marginTop: 2 },
  metaText: { fontSize: 12, color: '#64748B', marginTop: 2 },
  modalOverlay: {
    flex: 1,
    backgroundColor: 'rgba(15, 23, 42, 0.5)',
    justifyContent: 'center',
    padding: 20,
  },
  modalCard: {
    backgroundColor: 'white',
    borderRadius: 10,
    padding: 20,
    elevation: 5,
  },
  closeBtn: { alignSelf: 'flex-end', padding: 4 },
  modalHeader: { alignItems: 'center', marginBottom: 16 },
  modalName: { fontSize: 18, fontWeight: '700', color: '#0F172A', marginTop: 10 },
  modalSubtitle: { fontSize: 13, color: '#004a99', fontWeight: '600', marginTop: 4 },
  detailRow: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingVertical: 8,
    borderTopWidth: 1,
    borderTopColor: '#F1F5F9',
    gap: 8,
  },
  detailLabel: { fontSize: 13, fontWeight: '600', color: '#475569' },
  detailValue: { flex: 1, fontSize: 13, color: '#0F172A', textAlign: 'right' },
});
