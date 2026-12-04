import React, { useState, useCallback, useContext } from 'react';
import {
  View,
  ScrollView,
  Text,
  ActivityIndicator,
  RefreshControl,
  StyleSheet,
} from 'react-native';
import { useFocusEffect } from '@react-navigation/native';
import { Calendar, Clock } from 'lucide-react-native';
import SubHeader from '../components/SubHeader';
import { AuthContext } from '../auth/AuthContext';
import { getEffectiveSchoolId } from '../constants/config';
import { getExamSchedule } from '../services/examService';

export default function ExamScheduleScreen() {
  const { user } = useContext(AuthContext);
  const schoolId = getEffectiveSchoolId(user);

  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [errorMsg, setErrorMsg] = useState(null);

  const loadSchedule = useCallback(async () => {
    try {
      setErrorMsg(null);
      const data = await getExamSchedule(schoolId);
      setItems(Array.isArray(data) ? data : []);
    } catch (error) {
      setErrorMsg(
        error?.response?.data?.message || 'Unable to load exam schedule.'
      );
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [schoolId]);

  useFocusEffect(
    useCallback(() => {
      loadSchedule();
    }, [loadSchedule])
  );

  return (
    <View style={styles.screen}>
      <SubHeader title="Exam Schedule" />

      <ScrollView
        style={styles.scroll}
        contentContainerStyle={styles.content}
        refreshControl={
          <RefreshControl
            refreshing={refreshing}
            onRefresh={() => {
              setRefreshing(true);
              loadSchedule();
            }}
          />
        }
      >
        {loading ? (
          <View style={styles.centerBox}>
            <ActivityIndicator size="large" color="#0B4DA2" />
          </View>
        ) : errorMsg ? (
          <View style={styles.centerBox}>
            <Text style={styles.errorText}>{errorMsg}</Text>
          </View>
        ) : items.length === 0 ? (
          <View style={styles.emptyCard}>
            <Calendar size={36} color="#94A3B8" />
            <Text style={styles.emptyTitle}>No Scheduled Exams Yet</Text>
            <Text style={styles.emptySub}>
              Exam subject dates will appear here once scheduled by the administrator.
            </Text>
          </View>
        ) : (
          items.map((item) => (
            <View key={item.examSubjectId} style={styles.card}>
              <View style={styles.topRow}>
                <Text style={styles.subjectName}>
                  {item.subjectName}
                  {item.subjectCode ? ` (${item.subjectCode})` : ''}
                </Text>
                <View style={styles.classBadge}>
                  <Text style={styles.classBadgeText}>
                    Class {item.className}-{item.section}
                  </Text>
                </View>
              </View>

              <Text style={styles.examTitle}>
                {item.examName} ({item.academicYear})
              </Text>

              <View style={styles.metaRow}>
                <View style={styles.metaItem}>
                  <Calendar size={14} color="#0B4DA2" />
                  <Text style={styles.metaText}>{item.examDate}</Text>
                </View>
                {(item.startTime || item.endTime) && (
                  <View style={styles.metaItem}>
                    <Clock size={14} color="#0B4DA2" />
                    <Text style={styles.metaText}>
                      {String(item.startTime || '').slice(0, 5)}
                      {item.endTime ? ` - ${String(item.endTime).slice(0, 5)}` : ''}
                    </Text>
                  </View>
                )}
              </View>

              <Text style={styles.marksMeta}>
                Theory: {item.theoryMaxMarks} | Practical: {item.practicalMaxMarks} | Total: {item.maxMarks} (Pass: {item.passingMarks})
              </Text>
            </View>
          ))
        )}
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: '#F8FAFC' },
  scroll: { flex: 1 },
  content: { padding: 14, paddingBottom: 32 },
  centerBox: { paddingVertical: 40, alignItems: 'center' },
  errorText: { color: '#DC2626', fontSize: 14 },
  emptyCard: {
    backgroundColor: '#fff',
    borderRadius: 10,
    padding: 28,
    alignItems: 'center',
  },
  emptyTitle: { marginTop: 10, fontSize: 16, fontWeight: '700', color: '#1E293B' },
  emptySub: { marginTop: 6, fontSize: 13, color: '#64748B', textAlign: 'center' },
  card: {
    backgroundColor: '#fff',
    borderRadius: 10,
    padding: 14,
    marginBottom: 10,
    elevation: 2,
  },
  topRow: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  subjectName: { fontSize: 16, fontWeight: '700', color: '#0F172A', flex: 1 },
  classBadge: { backgroundColor: '#EFF6FF', paddingHorizontal: 8, paddingVertical: 3, borderRadius: 6 },
  classBadgeText: { fontSize: 11, fontWeight: '700', color: '#0B4DA2' },
  examTitle: { fontSize: 13, color: '#475569', marginTop: 3, fontWeight: '600' },
  metaRow: { flexDirection: 'row', gap: 14, marginTop: 8 },
  metaItem: { flexDirection: 'row', alignItems: 'center', gap: 5 },
  metaText: { fontSize: 12, fontWeight: '600', color: '#334155' },
  marksMeta: { fontSize: 11, color: '#64748B', marginTop: 6 },
});
