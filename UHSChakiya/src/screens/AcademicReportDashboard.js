import React, { useContext } from 'react';
import { View, ScrollView } from 'react-native';
import { BarChart3, Users, ClipboardList, BookOpen, TrendingUp, FileText, Award, Clock, Edit3 } from 'lucide-react-native';
import SubHeader from '../components/SubHeader';
import ActionCard from '../components/ActionCard';
import { AuthContext } from '../auth/AuthContext';
import styles from '../style/AcademicReportDashboardStyles';

export default function AcademicReportDashboard({ navigation }) {
  const { user } = useContext(AuthContext);
  const isAdmin = user?.role === 'ROLE_ADMIN';

  return (
    <ScrollView style={styles.mainContainer}>
      <SubHeader title="Academic Report" />

      {/* Grid Container */}
      <View style={styles.grid}>
        {/* Notice Management (Admin) / Notice Board (Others) */}
        <ActionCard 
          title={isAdmin ? 'Notice Management' : 'Notice Board'} 
          icon={FileText} 
          color="#3B82F6" // Blue
          onPress={() =>
            navigation.navigate('NOTICES_FROM_ACADEMIC', {
              screen: 'NoticeListScreen',
              params: { source: isAdmin ? 'academic' : 'viewer' },
            })
          }
        />
        
        {/* Attendance Management */}
        <ActionCard 
          title="Attendance" 
          icon={ClipboardList} 
          color="#10B981" // Emerald
          onPress={() => navigation.navigate('ATTENDANCE_FROM_ACADEMIC')}
        />

        {/* Marks Entry (Teacher & Admin) */}
        <ActionCard
          title="Upload Exam Marks"
          icon={Edit3}
          color="#0D9488"
          onPress={() => navigation.navigate('TEACHER_MARKS_ENTRY')}
        />

        {/* Student Performance */}
        <ActionCard 
          title="Student Performance" 
          icon={TrendingUp} 
          color="#F59E0B" // Amber
          onPress={() => navigation.navigate('RESULTS_PORTAL')}
        />

        {/* Class Reports */}
        <ActionCard 
          title="Class Reports" 
          icon={BarChart3} 
          color="#8B5CF6" // Violet
          onPress={() => navigation.navigate('CLASS_RESULTS')}
        />

        {/* Grade Analysis */}
        <ActionCard 
          title="Grade Analysis" 
          icon={Award} 
          color="#EC4899" // Pink
          onPress={() => navigation.navigate('CLASS_RESULTS')}
        />

        {/* Academic Calendar */}
        <ActionCard 
          title="Academic Calendar" 
          icon={Clock} 
          color="#06B6D4" // Cyan
          onPress={() => navigation.navigate('EXAM_SCHEDULE')}
        />

        {/* Exam Schedule */}
        <ActionCard 
          title="Exam Schedule" 
          icon={BookOpen} 
          color="#F97316" // Orange
          onPress={() => navigation.navigate('EXAM_SCHEDULE')}
        />

        {/* Student List */}
        <ActionCard 
          title="Student List" 
          icon={Users} 
          color="#6366F1" // Indigo
          onPress={() => navigation.navigate('STUDENTS', { screen: 'StudentList' })}
        />
      </View>
    </ScrollView>
  );
}
