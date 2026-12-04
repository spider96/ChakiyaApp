import React, { useContext } from 'react';
import { View, ScrollView, Text, StyleSheet } from 'react-native';
import {
  Layers,
  Users,
  GraduationCap,
  FileText,
  ClipboardList,
  ShieldAlert,
  Image as ImageIcon,
  Award,
  BookOpen,
} from 'lucide-react-native';
import SubHeader from '../components/SubHeader';
import ActionCard from '../components/ActionCard';
import { AuthContext } from '../auth/AuthContext';
import styles from '../style/StudentDashboardStyles';

export default function AdminDashboard({ navigation }) {
  const { user } = useContext(AuthContext);
  const isAdmin = user?.role === 'ROLE_ADMIN';

  if (!isAdmin) {
    return (
      <ScrollView style={styles.mainContainer}>
        <SubHeader title="Admin Dashboard" />
        <View style={restrictedStyles.card}>
          <ShieldAlert color="#B91C1C" size={32} />
          <Text style={restrictedStyles.title}>Admin Access Only</Text>
          <Text style={restrictedStyles.subtitle}>
            Only administrators can access Admin Dashboard controls.
          </Text>
        </View>
      </ScrollView>
    );
  }

  return (
    <ScrollView style={styles.mainContainer}>
      <SubHeader title="Admin Dashboard" />

      <View style={styles.grid}>
        <ActionCard
          title="Manage Academic Classes"
          icon={Layers}
          color="#0A5ED7"
          onPress={() => navigation.navigate('ManageClasses')}
        />
        <ActionCard
          title="Teacher Management"
          icon={Users}
          color="#4F46E5"
          onPress={() => navigation.getParent()?.navigate('TEACHERS')}
        />
        <ActionCard
          title="Student Management"
          icon={GraduationCap}
          color="#10B981"
          onPress={() => navigation.getParent()?.navigate('STUDENTS')}
        />
        <ActionCard
          title="Notice Management"
          icon={FileText}
          color="#3B82F6"
          onPress={() =>
            navigation.getParent()?.navigate('NOTICES', {
              screen: 'NoticeListScreen',
              params: { source: 'academic' },
            })
          }
        />
        <ActionCard
          title="Attendance"
          icon={ClipboardList}
          color="#F59E0B"
          onPress={() => navigation.getParent()?.navigate('ATTENDANCE')}
        />
        <ActionCard
          title="Gallery & Banners"
          icon={ImageIcon}
          color="#EC4899"
          onPress={() => navigation.navigate('AdminGallery')}
        />
        <ActionCard
          title="Exam Management"
          icon={Award}
          color="#0D9488"
          onPress={() => navigation.navigate('AdminExams')}
        />
        <ActionCard
          title="Master Subjects"
          icon={BookOpen}
          color="#7C3AED"
          onPress={() => navigation.navigate('ManageSubjects')}
        />
      </View>
    </ScrollView>
  );
}

const restrictedStyles = StyleSheet.create({
  card: {
    margin: 20,
    padding: 24,
    backgroundColor: 'white',
    borderRadius: 10,
    alignItems: 'center',
    elevation: 2,
  },
  title: {
    marginTop: 12,
    fontSize: 18,
    fontWeight: '700',
    color: '#B91C1C',
  },
  subtitle: {
    marginTop: 6,
    fontSize: 14,
    color: '#475569',
    textAlign: 'center',
  },
});
