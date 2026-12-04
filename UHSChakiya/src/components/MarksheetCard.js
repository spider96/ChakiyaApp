import React from 'react';
import { View, Text, TouchableOpacity, Share, StyleSheet } from 'react-native';
import { Share2, Award, CheckCircle2, XCircle } from 'lucide-react-native';

export default function MarksheetCard({ marksheet }) {
  if (!marksheet) return null;

  const handleShare = async () => {
    const lines = [
      `${marksheet.schoolName || 'School'} - Official Result`,
      `Exam: ${marksheet.examName} (${marksheet.academicYear})`,
      `Student: ${marksheet.studentName} | Adm No: ${marksheet.admissionNumber}`,
      `Class: ${marksheet.className}-${marksheet.section} | Roll No: ${marksheet.rollNumber || '-'}`,
      '--- Subjects ---',
      ...(marksheet.subjects || []).map((s) => {
        if (s.attendanceStatus === 'ABSENT') {
          return `${s.subjectName}: ABSENT (Max ${s.maxMarks})`;
        }
        if (s.attendanceStatus === 'EXEMPT') {
          return `${s.subjectName}: EXEMPT`;
        }
        const split =
          Number(s.practicalMaxMarks || 0) > 0
            ? ` (Th: ${s.theoryMarks ?? 0}/${s.theoryMaxMarks}, Pr: ${s.practicalMarks ?? 0}/${s.practicalMaxMarks})`
            : '';
        return `${s.subjectName}: ${s.totalMarks ?? 0}/${s.maxMarks}${split} [${s.grade}]`;
      }),
      `Total: ${marksheet.totalObtainedMarks}/${marksheet.totalMaxMarks} (${marksheet.percentage}%)`,
      `Result: ${marksheet.passed ? 'PASS' : 'FAIL'} | Division: ${marksheet.division} | Grade: ${marksheet.grade}`,
    ];

    try {
      await Share.share({ message: lines.join('\n') });
    } catch (_) {
      // Ignore share cancellation
    }
  };

  return (
    <View style={styles.card}>
      {/* Header */}
      <View style={styles.header}>
        <Text style={styles.schoolName}>
          {marksheet.schoolName || 'UCHCH MADHYAMIK VIDYALAYA CHAKIYA'}
        </Text>
        <Text style={styles.examTitle}>
          {marksheet.examName} ({marksheet.academicYear})
        </Text>
      </View>

      {/* Student Metadata */}
      <View style={styles.metaGrid}>
        <MetaItem label="Student" value={marksheet.studentName} />
        <MetaItem label="Father's Name" value={marksheet.fatherName || '-'} />
        <MetaItem label="Admission No" value={marksheet.admissionNumber} />
        <MetaItem
          label="Class & Roll"
          value={`Class ${marksheet.className}-${marksheet.section} (Roll ${marksheet.rollNumber || '-'})`}
        />
      </View>

      {/* Overall Result Banner */}
      <View
        style={[
          styles.resultBanner,
          marksheet.passed ? styles.passBanner : styles.failBanner,
        ]}
      >
        <View style={styles.resultBadgeRow}>
          {marksheet.passed ? (
            <CheckCircle2 size={20} color="#15803D" />
          ) : (
            <XCircle size={20} color="#B91C1C" />
          )}
          <Text
            style={[
              styles.resultHeading,
              { color: marksheet.passed ? '#15803D' : '#B91C1C' },
            ]}
          >
            {marksheet.passed ? 'PASSED' : 'FAIL'} — {marksheet.division}
          </Text>
        </View>
        {marksheet.rankInClass ? (
          <View style={styles.rankPill}>
            <Award size={14} color="#B45309" />
            <Text style={styles.rankText}>Rank #{marksheet.rankInClass}</Text>
          </View>
        ) : null}
      </View>

      {/* KPI Row */}
      <View style={styles.kpiRow}>
        <KpiBox
          label="Total Marks"
          value={`${marksheet.totalObtainedMarks}/${marksheet.totalMaxMarks}`}
        />
        <KpiBox label="Percentage" value={`${marksheet.percentage}%`} />
        <KpiBox label="Grade" value={marksheet.grade} />
      </View>

      {/* Subject Breakdown Table */}
      <View style={styles.tableHeader}>
        <Text style={[styles.th, { flex: 2.1 }]}>Subject</Text>
        <Text style={[styles.th, styles.centerCol]}>Th</Text>
        <Text style={[styles.th, styles.centerCol]}>Pr</Text>
        <Text style={[styles.th, styles.centerCol]}>Tot</Text>
        <Text style={[styles.th, styles.centerCol]}>Gr</Text>
      </View>

      {(marksheet.subjects || []).map((subj) => {
        const isAb = subj.attendanceStatus === 'ABSENT';
        const isEx = subj.attendanceStatus === 'EXEMPT';
        const hasPr = Number(subj.practicalMaxMarks || 0) > 0;
        return (
          <View key={subj.examSubjectId} style={styles.tableRow}>
            <View style={{ flex: 2.1 }}>
              <Text style={styles.subjName}>{subj.subjectName}</Text>
              <Text style={styles.subjMax}>
                Max: {subj.maxMarks} | Pass: {subj.passingMarks}
              </Text>
            </View>
            <Text style={[styles.td, styles.centerCol]}>
              {isAb ? 'AB' : isEx ? 'EX' : subj.theoryMarks ?? '-'}
            </Text>
            <Text style={[styles.td, styles.centerCol]}>
              {isAb || isEx ? '-' : hasPr ? subj.practicalMarks ?? '-' : '-'}
            </Text>
            <Text
              style={[
                styles.td,
                styles.centerCol,
                { fontWeight: '700', color: subj.passed ? '#0F172A' : '#DC2626' },
              ]}
            >
              {isAb ? '0' : isEx ? 'EX' : subj.totalMarks ?? '-'}
            </Text>
            <Text
              style={[
                styles.td,
                styles.centerCol,
                { fontWeight: '700', color: subj.passed ? '#15803D' : '#DC2626' },
              ]}
            >
              {subj.grade}
            </Text>
          </View>
        );
      })}

      <TouchableOpacity style={styles.shareBtn} onPress={handleShare}>
        <Share2 size={16} color="#0B4DA2" />
        <Text style={styles.shareText}>Share Marksheet</Text>
      </TouchableOpacity>
    </View>
  );
}

const MetaItem = ({ label, value }) => (
  <View style={styles.metaItem}>
    <Text style={styles.metaLabel}>{label}</Text>
    <Text style={styles.metaValue}>{value}</Text>
  </View>
);

const KpiBox = ({ label, value }) => (
  <View style={styles.kpiBox}>
    <Text style={styles.kpiValue}>{value}</Text>
    <Text style={styles.kpiLabel}>{label}</Text>
  </View>
);

const styles = StyleSheet.create({
  card: {
    backgroundColor: '#fff',
    borderRadius: 12,
    overflow: 'hidden',
    elevation: 3,
    borderWidth: 1,
    borderColor: '#E2E8F0',
  },
  header: { backgroundColor: '#004A99', padding: 14, alignItems: 'center' },
  schoolName: { color: '#fff', fontSize: 15, fontWeight: '700', textAlign: 'center' },
  examTitle: { color: '#FDE68A', fontSize: 13, fontWeight: '700', marginTop: 4 },
  metaGrid: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    padding: 12,
    backgroundColor: '#F8FAFC',
    borderBottomWidth: 1,
    borderBottomColor: '#E2E8F0',
  },
  metaItem: { width: '50%', marginBottom: 8, paddingRight: 6 },
  metaLabel: { fontSize: 11, color: '#64748B' },
  metaValue: { fontSize: 13, fontWeight: '700', color: '#0F172A' },
  resultBanner: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingHorizontal: 14,
    paddingVertical: 10,
  },
  passBanner: { backgroundColor: '#DCFCE7' },
  failBanner: { backgroundColor: '#FEE2E2' },
  resultBadgeRow: { flexDirection: 'row', alignItems: 'center', gap: 6 },
  resultHeading: { fontSize: 14, fontWeight: '700' },
  rankPill: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 4,
    backgroundColor: '#FEF3C7',
    paddingHorizontal: 8,
    paddingVertical: 3,
    borderRadius: 12,
  },
  rankText: { fontSize: 12, fontWeight: '700', color: '#92400E' },
  kpiRow: {
    flexDirection: 'row',
    borderBottomWidth: 1,
    borderBottomColor: '#E2E8F0',
  },
  kpiBox: {
    flex: 1,
    paddingVertical: 10,
    alignItems: 'center',
    borderRightWidth: 1,
    borderRightColor: '#F1F5F9',
  },
  kpiValue: { fontSize: 15, fontWeight: '700', color: '#0B4DA2' },
  kpiLabel: { fontSize: 11, color: '#64748B', marginTop: 2 },
  tableHeader: {
    flexDirection: 'row',
    backgroundColor: '#EFF6FF',
    paddingHorizontal: 12,
    paddingVertical: 8,
    borderBottomWidth: 1,
    borderBottomColor: '#CBD5E1',
  },
  th: { fontSize: 12, fontWeight: '700', color: '#0F172A' },
  tableRow: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: 12,
    paddingVertical: 9,
    borderBottomWidth: 1,
    borderBottomColor: '#F1F5F9',
  },
  centerCol: { flex: 0.75, textAlign: 'center' },
  subjName: { fontSize: 13, fontWeight: '600', color: '#0F172A' },
  subjMax: { fontSize: 10, color: '#64748B' },
  td: { fontSize: 13, color: '#334155' },
  shareBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 6,
    margin: 12,
    paddingVertical: 10,
    borderRadius: 8,
    borderWidth: 1,
    borderColor: '#0B4DA2',
    backgroundColor: '#EFF6FF',
  },
  shareText: { color: '#0B4DA2', fontWeight: '700', fontSize: 13 },
});
