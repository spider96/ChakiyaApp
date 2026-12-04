import React, { useState, useCallback, useContext } from 'react';
import { useFocusEffect } from '@react-navigation/native';
import styles from '../style/UserProfileStyles';
import SubHeader from '../components/SubHeader';
import {
  View,
  Text,
  Image,
  ScrollView,
  TouchableOpacity,
  ActivityIndicator,
  Alert,
  RefreshControl,
} from 'react-native';
import { Camera } from 'lucide-react-native';
import { AuthContext } from '../auth/AuthContext';
import { getMyProfile, updateMyAvatar } from '../services/profileService';
import { getImage } from '../services/MediaService';
import { handleImageUpload } from '../utils/utils';

const Field = ({ label, value }) => (
  <View style={styles.field}>
    <Text style={styles.label}>{label}</Text>
    <Text style={styles.value}>{value || 'Not provided'}</Text>
    <View style={[styles.divider, { backgroundColor: '#e0e0e0' }]} />
  </View>
);

const Section = ({ title, children }) => (
  <View style={styles.section}>
    <Text style={styles.sectionTitle}>{title}</Text>
    {children}
  </View>
);

const formatAddress = (line1, district, state, pin) => {
  const parts = [line1, district, state, pin].filter(Boolean);
  return parts.length > 0 ? parts.join(', ') : 'Not provided';
};

const ProfileScreen = () => {
  const { user } = useContext(AuthContext);
  const [profile, setProfile] = useState(null);
  const [avatarUri, setAvatarUri] = useState(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [updatingPhoto, setUpdatingPhoto] = useState(false);

  const loadProfile = useCallback(async () => {
    try {
      const data = await getMyProfile();
      setProfile(data);
      if (data?.imageUrl) {
        try {
          const signed = await getImage(data.imageUrl);
          setAvatarUri(signed);
        } catch {
          setAvatarUri(null);
        }
      } else {
        setAvatarUri(null);
      }
    } catch (error) {
      console.error('Failed to load profile:', error);
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Unable to load your profile.'
      );
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      loadProfile();
    }, [loadProfile])
  );

  const handleChangePhoto = () => {
    if (updatingPhoto) return;
    handleImageUpload(async (uploadedImageUrl) => {
      try {
        setUpdatingPhoto(true);
        const updated = await updateMyAvatar(uploadedImageUrl);
        setProfile(updated);
        const signed = await getImage(updated?.imageUrl || uploadedImageUrl);
        setAvatarUri(signed);
        Alert.alert('Success', 'Profile picture updated successfully.');
      } catch (error) {
        Alert.alert(
          'Error',
          error?.response?.data?.message || 'Failed to update profile picture.'
        );
      } finally {
        setUpdatingPhoto(false);
      }
    });
  };

  if (loading) {
    return (
      <View style={styles.container}>
        <SubHeader title="My Profile" />
        <View style={{ flex: 1, justifyContent: 'center', alignItems: 'center' }}>
          <ActivityIndicator size="large" color="#1976D2" />
        </View>
      </View>
    );
  }

  const displayName = profile?.name || user?.name || 'User';
  const displayRole = (profile?.role || user?.role || '').replace('ROLE_', '');
  const initial = displayName[0] ? displayName[0].toUpperCase() : 'U';

  return (
    <View style={styles.container}>
      <SubHeader title="My Profile" />
      <ScrollView
        refreshControl={
          <RefreshControl
            refreshing={refreshing}
            onRefresh={() => {
              setRefreshing(true);
              loadProfile();
            }}
            colors={['#1976D2']}
          />
        }
      >
        {/* Profile Card */}
        <View style={styles.profileCard}>
          {avatarUri ? (
            <Image source={{ uri: avatarUri }} style={styles.avatar} />
          ) : (
            <View
              style={[
                styles.avatar,
                {
                  backgroundColor: '#1976D2',
                  justifyContent: 'center',
                  alignItems: 'center',
                },
              ]}
            >
              <Text style={{ color: '#fff', fontSize: 34, fontWeight: 'bold' }}>
                {initial}
              </Text>
            </View>
          )}

          <Text style={styles.name}>{displayName}</Text>
          <Text style={styles.role}>
            {displayRole}
            {profile?.username ? ` • @${profile.username}` : ''}
          </Text>

          <TouchableOpacity
            style={[
              styles.editProfileBtn,
              {
                marginTop: 12,
                flexDirection: 'row',
                gap: 8,
                paddingHorizontal: 20,
                paddingVertical: 10,
                opacity: updatingPhoto ? 0.6 : 1,
              },
            ]}
            onPress={handleChangePhoto}
            disabled={updatingPhoto}
          >
            <Camera color="#fff" size={16} />
            <Text style={styles.btnText}>
              {updatingPhoto ? 'Updating Photo...' : 'Change Profile Picture'}
            </Text>
          </TouchableOpacity>
        </View>

        <View
          style={{
            backgroundColor: '#E3F2FD',
            marginHorizontal: 12,
            marginVertical: 6,
            padding: 10,
            borderRadius: 5,
          }}
        >
          <Text style={{ fontSize: 12, color: '#0D47A1' }}>
            Profile details are managed by School Administration. Only your profile picture can be updated here.
          </Text>
        </View>

        <Section title="Basic Identity">
          <Field label="Full Name" value={profile?.name} />
          <Field label="Username" value={profile?.username} />
          <Field label="Gender" value={profile?.gender} />
          <Field label="Date of Birth" value={profile?.dateOfBirth} />
          <Field label="Social Category" value={profile?.socialCategory} />
          <Field label="Religion" value={profile?.religion} />
          <Field label="Blood Group" value={profile?.bloodGroup} />
          <Field label="Marital Status" value={profile?.maritalStatus} />
        </Section>

        <Section title="Contact & Government IDs">
          <Field label="Email" value={profile?.email} />
          <Field label="Mobile" value={profile?.mobileNumber} />
          <Field label="Aadhaar Number" value={profile?.aadhaarNumber} />
          <Field label="PAN Number" value={profile?.panNumber} />
          <Field label="Father's Name" value={profile?.fatherName} />
          <Field label="Mother's Name" value={profile?.motherName} />
        </Section>

        <Section title="Appointment & Posting Details">
          <Field label="School Name" value={profile?.schoolName} />
          <Field label="Appointed Subject" value={profile?.appointedSubject} />
          <Field label="Teacher Type" value={profile?.teacherType} />
          <Field label="Nature of Appointment" value={profile?.natureOfAppointment} />
          <Field label="Class Category" value={profile?.classCategory} />
          <Field label="BPSC Roll Number" value={profile?.bpscRollNumber} />
          <Field label="Date of Joining Service" value={profile?.dateOfJoiningService} />
          <Field label="Current School Joining" value={profile?.currentSchoolJoiningDate} />
          <Field label="Posting District" value={profile?.postingDistrict} />
          <Field label="Posting Block" value={profile?.postingBlock} />
          <Field label="Cluster" value={profile?.cluster} />
        </Section>

        <Section title="Address Details">
          <Field
            label="Permanent Address"
            value={formatAddress(
              profile?.permanentAddressLine1,
              profile?.permanentDistrict,
              profile?.permanentState,
              profile?.permanentPinCode
            )}
          />
          <Field
            label="Current Address"
            value={formatAddress(
              profile?.currentAddressLine1,
              profile?.currentDistrict,
              profile?.currentState,
              profile?.currentPinCode
            )}
          />
        </Section>
      </ScrollView>
    </View>
  );
};

export default ProfileScreen;
