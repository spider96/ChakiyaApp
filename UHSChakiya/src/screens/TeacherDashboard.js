import React from 'react';
import { View, ScrollView } from 'react-native';
import { Plus, Users, UserCheck, ClipboardList, Edit3, BarChart3 } from 'lucide-react-native';
import SubHeader from '../components/SubHeader';
import ActionCard from '../components/ActionCard';
import styles from '../style/TeacherDashboardStyles';

export default function TeacherDashboard({ navigation }) {
  return (
    <ScrollView style={styles.mainContainer}>
      <SubHeader title="Teacher Dashboard" />

      <View style={styles.grid}>
        <ActionCard
          title="Add Teacher"
          icon={Plus}
          color="#4F46E5"
          onPress={() => navigation.navigate('ADD_TEACHER')}
        />
        <ActionCard
          title="All Teachers"
          icon={Users}
          color="#0A5ED7"
          onPress={() => navigation.navigate('TeacherList')}
        />
        <ActionCard
          title="Update Profile"
          icon={UserCheck}
          color="#10B981"
          onPress={() => navigation.navigate('UPDATE_TEACHER')}
        />
        <ActionCard
          title="Attendance"
          icon={ClipboardList}
          color="#F59E0B"
          onPress={() => navigation.getParent()?.navigate('ATTENDANCE')}
        />
        <ActionCard
          title="Upload Exam Marks"
          icon={Edit3}
          color="#0D9488"
          onPress={() =>
            navigation.getParent()?.navigate('ACADEMIC_REPORT', {
              screen: 'TEACHER_MARKS_ENTRY',
            })
          }
        />
        <ActionCard
          title="Class Results"
          icon={BarChart3}
          color="#7C3AED"
          onPress={() =>
            navigation.getParent()?.navigate('ACADEMIC_REPORT', {
              screen: 'CLASS_RESULTS',
            })
          }
        />
      </View>
    </ScrollView>
  );
}
