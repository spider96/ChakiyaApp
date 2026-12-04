import React, { useState, useCallback, useContext, useMemo, useEffect } from 'react';
import {
  View,
  ScrollView,
  Text,
  TextInput,
  TouchableOpacity,
  ActivityIndicator,
  Alert,
  StyleSheet,
} from 'react-native';
import { useFocusEffect } from '@react-navigation/native';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { Search, Award, RotateCcw } from 'lucide-react-native';
import SubHeader from '../components/SubHeader';
import DropdownComponent from '../components/Dropdown';
import DatePickerInput from '../components/DatePickerInput';
import MarksheetCard from '../components/MarksheetCard';
import { AuthContext } from '../auth/AuthContext';
import { getEffectiveSchoolId } from '../constants/config';
import {
  getPublishedExams,
  lookupPublishedResult,
} from '../services/examService';

const LEGACY_LAST_RESULT_KEY = 'last_viewed_portal_marksheet';

export default function ResultsPortalScreen() {
  const { user } = useContext(AuthContext);
  const schoolId = getEffectiveSchoolId(user);

  const [publishedExams, setPublishedExams] = useState([]);
  const [selectedExamId, setSelectedExamId] = useState(null);
  const [admissionNumber, setAdmissionNumber] = useState('');
  const [dateOfBirth, setDateOfBirth] = useState('');

  const [loadingExams, setLoadingExams] = useState(true);
  const [searching, setSearching] = useState(false);
  const [marksheet, setMarksheet] = useState(null);
  const [errorMsg, setErrorMsg] = useState(null);

  const resetPortalState = useCallback(() => {
    setAdmissionNumber('');
    setDateOfBirth('');
    setMarksheet(null);
    setErrorMsg(null);
  }, []);

  useEffect(() => {
    resetPortalState();
    AsyncStorage.removeItem(LEGACY_LAST_RESULT_KEY).catch(() => {});
  }, [user?.token, user?.role, resetPortalState]);

  const loadPublished = useCallback(async () => {
    try {
      setErrorMsg(null);
      const data = await getPublishedExams(schoolId);
      const list = Array.isArray(data) ? data : [];
      setPublishedExams(list);
      setSelectedExamId((prev) => {
        if (prev && list.some((e) => e.examId === prev)) {
          return prev;
        }
        return list.length > 0 ? list[0].examId : null;
      });
    } catch (error) {
      setErrorMsg(
        error?.response?.data?.message || 'Unable to load published exams.'
      );
    } finally {
      setLoadingExams(false);
    }
  }, [schoolId]);

  useFocusEffect(
    useCallback(() => {
      AsyncStorage.removeItem(LEGACY_LAST_RESULT_KEY).catch(() => {});
      loadPublished();
      return () => {
        resetPortalState();
      };
    }, [loadPublished, resetPortalState])
  );

  const examOptions = useMemo(
    () =>
      publishedExams.map((e) => ({
        label: `${e.examName} (${e.academicYear})`,
        value: e.examId,
      })),
    [publishedExams]
  );

  const selectedExamInfo = useMemo(
    () => publishedExams.find((e) => e.examId === selectedExamId) || null,
    [publishedExams, selectedExamId]
  );

  const handleLookup = async () => {
    if (!selectedExamId) {
      Alert.alert('Select Exam', 'Please choose a published exam.');
      return;
    }
    if (!admissionNumber.trim() || !dateOfBirth) {
      Alert.alert(
        'Required Details',
        'Please enter your Admission Number and Date of Birth.'
      );
      return;
    }

    setSearching(true);
    setErrorMsg(null);
    try {
      const result = await lookupPublishedResult(schoolId, {
        examId: selectedExamId,
        admissionNumber: admissionNumber.trim(),
        dateOfBirth,
      });
      setMarksheet(result);
    } catch (error) {
      setMarksheet(null);
      setErrorMsg(
        error?.response?.data?.message ||
          'Result not found. Please check your Admission Number and Date of Birth.'
      );
    } finally {
      setSearching(false);
    }
  };

  return (
    <View style={styles.screen}>
      <SubHeader title="Results Portal" />

      <ScrollView style={styles.scroll} contentContainerStyle={styles.content}>
        <View style={styles.lookupCard}>
          <View style={styles.cardHeaderRow}>
            <Award size={20} color="#0B4DA2" />
            <Text style={styles.cardTitle}>Check Exam Result</Text>
          </View>
          <Text style={styles.cardSub}>
            Enter your Admission Number and Date of Birth to view your official marksheet.
          </Text>

          {loadingExams ? (
            <ActivityIndicator
              size="small"
              color="#0B4DA2"
              style={{ marginVertical: 14 }}
            />
          ) : examOptions.length === 0 ? (
            <View style={styles.emptyBox}>
              <Text style={styles.emptyText}>
                No published exam results are available yet.
              </Text>
            </View>
          ) : (
            <>
              <Text style={styles.label}>Published Exam *</Text>
              <View style={styles.dropdownWrap}>
                <DropdownComponent
                  data={examOptions}
                  value={selectedExamId}
                  onChange={setSelectedExamId}
                  placeholder="Select Exam"
                />
              </View>

              {selectedExamInfo?.publishedClasses?.length > 0 && (
                <Text style={styles.classesNote}>
                  Published Classes:{' '}
                  {selectedExamInfo.publishedClasses
                    .map((c) => `${c.className}-${c.section}`)
                    .join(', ')}
                </Text>
              )}

              <Text style={styles.label}>Admission Number *</Text>
              <TextInput
                style={styles.input}
                placeholder="e.g., ADM-101"
                placeholderTextColor="#94A3B8"
                autoCapitalize="characters"
                value={admissionNumber}
                onChangeText={setAdmissionNumber}
              />

              <Text style={styles.label}>Date of Birth *</Text>
              <View style={styles.pickerWrap}>
                <DatePickerInput
                  value={dateOfBirth}
                  onChange={setDateOfBirth}
                  placeholder="Select Date of Birth"
                />
              </View>

              <TouchableOpacity
                style={[styles.searchBtn, searching && styles.disabledBtn]}
                disabled={searching}
                onPress={handleLookup}
              >
                {searching ? (
                  <ActivityIndicator size="small" color="#fff" />
                ) : (
                  <>
                    <Search size={16} color="#fff" />
                    <Text style={styles.searchBtnText}>View Result</Text>
                  </>
                )}
              </TouchableOpacity>
            </>
          )}

          {Boolean(errorMsg) && (
            <View style={styles.errorBox}>
              <Text style={styles.errorText}>{errorMsg}</Text>
            </View>
          )}
        </View>

        {marksheet && (
          <View style={styles.marksheetWrap}>
            <TouchableOpacity
              style={styles.clearBtn}
              onPress={resetPortalState}
            >
              <RotateCcw size={14} color="#475569" />
              <Text style={styles.clearBtnText}>Clear Result</Text>
            </TouchableOpacity>
            <MarksheetCard marksheet={marksheet} />
          </View>
        )}
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: '#F8FAFC' },
  scroll: { flex: 1 },
  content: { padding: 14, paddingBottom: 32 },
  lookupCard: {
    backgroundColor: '#fff',
    borderRadius: 12,
    padding: 16,
    elevation: 2,
    marginBottom: 16,
  },
  cardHeaderRow: { flexDirection: 'row', alignItems: 'center', gap: 8 },
  cardTitle: { fontSize: 17, fontWeight: '700', color: '#0F172A' },
  cardSub: { fontSize: 12, color: '#64748B', marginTop: 4, marginBottom: 12 },
  emptyBox: { backgroundColor: '#F1F5F9', padding: 14, borderRadius: 8 },
  emptyText: { fontSize: 13, color: '#475569', textAlign: 'center' },
  label: { fontSize: 12, fontWeight: '700', color: '#334155', marginBottom: 4 },
  dropdownWrap: { marginBottom: 8 },
  classesNote: { fontSize: 11, color: '#0B4DA2', fontWeight: '600', marginBottom: 10 },
  input: {
    borderWidth: 1,
    borderColor: '#CBD5E1',
    borderRadius: 8,
    paddingHorizontal: 12,
    paddingVertical: 10,
    fontSize: 14,
    color: '#0F172A',
    backgroundColor: '#F8FAFC',
    marginBottom: 10,
  },
  pickerWrap: { marginBottom: 14 },
  searchBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
    backgroundColor: '#0B4DA2',
    paddingVertical: 12,
    borderRadius: 8,
  },
  searchBtnText: { color: '#fff', fontWeight: '700', fontSize: 14 },
  disabledBtn: { opacity: 0.6 },
  errorBox: {
    marginTop: 12,
    backgroundColor: '#FEF2F2',
    padding: 10,
    borderRadius: 8,
  },
  errorText: { color: '#B91C1C', fontSize: 13, fontWeight: '600' },
  marksheetWrap: { marginBottom: 20 },
  clearBtn: {
    alignSelf: 'flex-end',
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
    paddingHorizontal: 10,
    paddingVertical: 6,
    borderRadius: 6,
    backgroundColor: '#E2E8F0',
    marginBottom: 8,
  },
  clearBtnText: { fontSize: 12, fontWeight: '600', color: '#334155' },
});
