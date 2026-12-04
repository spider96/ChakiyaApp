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
  Image,
  ActivityIndicator,
} from 'react-native';
import { Camera, Upload } from 'lucide-react-native';
import SubHeader from '../components/SubHeader';
import DropdownComponent from '../components/Dropdown';
import DatePickerInput from '../components/DatePickerInput';
import UpdateTeacherStyles from '../style/UpdateTeacherStyles';
import { AuthContext } from '../auth/AuthContext';
import { getEffectiveSchoolId } from '../constants/config';
import {
  getTeachersBySchool,
  getTeacherProfileByQuery,
  getTeacherProfileByUserId,
  upsertTeacherProfile,
} from '../services/teacherService';
import { getImage } from '../services/MediaService';
import { handleImageUpload } from '../utils/utils';

const EMPTY_FORM = {
  name: '',
  gender: '',
  dateOfBirth: '',
  socialCategory: '',
  religion: '',
  panNumber: '',
  fatherName: '',
  motherName: '',
  maritalStatus: '',
  bloodGroup: '',
  aadhaarNumber: '',
  email: '',
  bpscRollNumber: '',
  natureOfAppointment: '',
  teacherType: '',
  dateOfJoiningService: '',
  classCategory: '',
  appointedSubject: '',
  postingDistrict: '',
  postingBlock: '',
  cluster: '',
  schoolName: '',
  appointmentLevel: '',
  appointingAuthority: '',
  currentSchoolJoiningDate: '',
  appointmentCategory: '',
  mobileNumber: '',
  permanentAddressLine1: '',
  permanentDistrict: '',
  permanentPinCode: '',
  permanentState: '',
  currentAddressLine1: '',
  currentDistrict: '',
  currentPinCode: '',
  currentState: '',
};

const GENDER_OPTIONS = [
  { label: 'Male', value: 'MALE' },
  { label: 'Female', value: 'FEMALE' },
  { label: 'Other', value: 'OTHER' },
];

const SOCIAL_CATEGORY_OPTIONS = [
  { label: 'General', value: 'GEN' },
  { label: 'OBC', value: 'OBC' },
  { label: 'EBC', value: 'EBC' },
  { label: 'SC', value: 'SC' },
  { label: 'ST', value: 'ST' },
];

const MARITAL_STATUS_OPTIONS = [
  { label: 'Married', value: 'Married' },
  { label: 'Unmarried', value: 'Unmarried' },
  { label: 'Other', value: 'Other' },
];

const BLOOD_GROUP_OPTIONS = [
  { label: 'A+', value: 'A+' },
  { label: 'A-', value: 'A-' },
  { label: 'B+', value: 'B+' },
  { label: 'B-', value: 'B-' },
  { label: 'O+', value: 'O+' },
  { label: 'O-', value: 'O-' },
  { label: 'AB+', value: 'AB+' },
  { label: 'AB-', value: 'AB-' },
];

const mapProfileToForm = (data) => ({
  name: data?.name || '',
  gender: data?.gender || '',
  dateOfBirth: data?.dateOfBirth || '',
  socialCategory: data?.socialCategory || '',
  religion: data?.religion || '',
  panNumber: data?.panNumber || '',
  fatherName: data?.fatherName || '',
  motherName: data?.motherName || '',
  maritalStatus: data?.maritalStatus || '',
  bloodGroup: data?.bloodGroup || '',
  aadhaarNumber: data?.aadhaarNumber || '',
  email: data?.email || '',
  bpscRollNumber: data?.bpscRollNumber || '',
  natureOfAppointment: data?.natureOfAppointment || '',
  teacherType: data?.teacherType || '',
  dateOfJoiningService: data?.dateOfJoiningService || '',
  classCategory: data?.classCategory || '',
  appointedSubject: data?.appointedSubject || '',
  postingDistrict: data?.postingDistrict || '',
  postingBlock: data?.postingBlock || '',
  cluster: data?.cluster || '',
  schoolName: data?.schoolName || '',
  appointmentLevel: data?.appointmentLevel || '',
  appointingAuthority: data?.appointingAuthority || '',
  currentSchoolJoiningDate: data?.currentSchoolJoiningDate || '',
  appointmentCategory: data?.appointmentCategory || '',
  mobileNumber: data?.mobileNumber || '',
  permanentAddressLine1: data?.permanentAddressLine1 || '',
  permanentDistrict: data?.permanentDistrict || '',
  permanentPinCode: data?.permanentPinCode || '',
  permanentState: data?.permanentState || '',
  currentAddressLine1: data?.currentAddressLine1 || '',
  currentDistrict: data?.currentDistrict || '',
  currentPinCode: data?.currentPinCode || '',
  currentState: data?.currentState || '',
});

export default function UpdateTeacherScreen({ navigation, route }) {
  const { user } = useContext(AuthContext);
  const schoolId = getEffectiveSchoolId(user);
  const preselectedUserId = route?.params?.userId || null;

  const [searchQuery, setSearchQuery] = useState(
    preselectedUserId ? String(preselectedUserId) : ''
  );
  const [teacherOptions, setTeacherOptions] = useState([]);
  const [selectedTeacherId, setSelectedTeacherId] = useState(preselectedUserId);
  const [teacher, setTeacher] = useState(null);
  const [isSearching, setIsSearching] = useState(false);
  const [isSaving, setIsSaving] = useState(false);
  const [errors, setErrors] = useState({});
  const [teacherImage, setTeacherImage] = useState(null);
  const [teacherDispImage, setTeacherDispImage] = useState(null);
  const [teacherFound, setTeacherFound] = useState(false);
  const [formData, setFormData] = useState(EMPTY_FORM);

  const populateTeacher = useCallback(async (teacherData) => {
    setTeacher(teacherData);
    setTeacherFound(true);
    setSelectedTeacherId(teacherData.userId);
    setSearchQuery(teacherData.username || String(teacherData.userId || ''));
    setFormData(mapProfileToForm(teacherData));
    setErrors({});

    const imageKey = teacherData.imageUrl || null;
    setTeacherImage(imageKey);
    if (imageKey) {
      try {
        const displayUrl = await getImage(imageKey);
        setTeacherDispImage(displayUrl);
      } catch {
        setTeacherDispImage(null);
      }
    } else {
      setTeacherDispImage(null);
    }
  }, []);

  useEffect(() => {
    let mounted = true;
    const loadDirectory = async () => {
      try {
        const list = await getTeachersBySchool(schoolId);
        if (mounted && Array.isArray(list)) {
          setTeacherOptions(
            list.map((t) => ({
              label: `${t.name} (@${t.username})`,
              value: t.id,
            }))
          );
        }
      } catch (err) {
        console.log('Could not load teacher picker:', err?.message);
      }
    };
    loadDirectory();
    return () => {
      mounted = false;
    };
  }, [schoolId]);

  useEffect(() => {
    if (!preselectedUserId) return;
    let mounted = true;
    const loadPreselected = async () => {
      setIsSearching(true);
      try {
        const data = await getTeacherProfileByUserId(preselectedUserId);
        if (mounted && data) {
          await populateTeacher(data);
        }
      } catch (error) {
        Alert.alert(
          'Error',
          error?.response?.data?.message || 'Failed to load teacher profile'
        );
      } finally {
        if (mounted) setIsSearching(false);
      }
    };
    loadPreselected();
    return () => {
      mounted = false;
    };
  }, [preselectedUserId, populateTeacher]);

  const handleSearchTeacher = async (overrideUserId = null) => {
    const query = overrideUserId ? String(overrideUserId) : searchQuery.trim();
    if (!query) {
      Alert.alert('Validation', 'Please select a teacher or enter a User ID / Username');
      return;
    }
    setIsSearching(true);
    try {
      const teacherData = overrideUserId
        ? await getTeacherProfileByUserId(overrideUserId)
        : await getTeacherProfileByQuery(query);

      if (teacherData) {
        await populateTeacher(teacherData);
      } else {
        Alert.alert('Not Found', `No teacher profile found for: ${query}`);
        setTeacherFound(false);
      }
    } catch (error) {
      console.error('Error searching teacher:', error);
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Failed to load teacher profile.'
      );
      setTeacherFound(false);
    } finally {
      setIsSearching(false);
    }
  };

  const handleClearSearch = () => {
    setSearchQuery('');
    setSelectedTeacherId(null);
    setTeacher(null);
    setTeacherFound(false);
    setFormData(EMPTY_FORM);
    setTeacherImage(null);
    setTeacherDispImage(null);
    setErrors({});
  };

  const updateField = (field, value) => {
    setFormData((prev) => ({ ...prev, [field]: value }));
    if (errors[field]) {
      setErrors((prev) => ({ ...prev, [field]: '' }));
    }
  };

  const copyPermanentToCurrent = () => {
    setFormData((prev) => ({
      ...prev,
      currentAddressLine1: prev.permanentAddressLine1,
      currentDistrict: prev.permanentDistrict,
      currentPinCode: prev.permanentPinCode,
      currentState: prev.permanentState,
    }));
  };

  const validateForm = () => {
    const newErrors = {};
    if (!formData.name.trim()) {
      newErrors.name = 'Teacher name is required';
    }
    if (formData.email.trim() && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(formData.email.trim())) {
      newErrors.email = 'Invalid email format';
    }
    if (formData.mobileNumber.trim() && !/^[0-9]{10}$/.test(formData.mobileNumber.trim())) {
      newErrors.mobileNumber = 'Mobile number must be 10 digits';
    }
    if (formData.aadhaarNumber.trim() && !/^[0-9]{12}$/.test(formData.aadhaarNumber.trim())) {
      newErrors.aadhaarNumber = 'Aadhaar number must be 12 digits';
    }
    if (formData.panNumber.trim() && !/^[A-Z]{5}[0-9]{4}[A-Z]{1}$/.test(formData.panNumber.trim())) {
      newErrors.panNumber = 'Invalid PAN format (e.g. ABCDE1234F)';
    }
    if (formData.permanentPinCode.trim() && !/^[0-9]{6}$/.test(formData.permanentPinCode.trim())) {
      newErrors.permanentPinCode = 'PIN code must be 6 digits';
    }
    if (formData.currentPinCode.trim() && !/^[0-9]{6}$/.test(formData.currentPinCode.trim())) {
      newErrors.currentPinCode = 'PIN code must be 6 digits';
    }

    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  };

  const handleSave = async () => {
    if (!validateForm()) {
      Alert.alert('Validation Error', 'Please fix the highlighted fields before saving.');
      return;
    }

    const targetUserId = teacher?.userId;
    if (!targetUserId) {
      Alert.alert('Error', 'Missing target teacher user ID.');
      return;
    }

    setIsSaving(true);
    try {
      const payload = {
        ...formData,
        userId: targetUserId,
        schoolId: teacher?.schoolId || schoolId,
        imageUrl: teacherImage || null,
      };

      await upsertTeacherProfile(targetUserId, payload);
      Alert.alert('Success', 'Teacher profile updated successfully!', [
        { text: 'OK', onPress: () => navigation.pop() },
      ]);
    } catch (error) {
      console.error('Error updating teacher:', error);
      const data = error?.response?.data;
      const errMsg =
        (data?.errors && typeof data.errors === 'object'
          ? Object.values(data.errors)[0]
          : null) ||
        data?.message ||
        'Failed to update profile.';
      Alert.alert('Error', String(errMsg));
    } finally {
      setIsSaving(false);
    }
  };

  const handleCancel = () => navigation.pop();

  return (
    <View style={UpdateTeacherStyles.container}>
      <SubHeader title="Update Teacher Profile" />

      <KeyboardAvoidingView
        behavior={Platform.OS === 'ios' ? 'padding' : 'height'}
        style={UpdateTeacherStyles.container}
      >
        <ScrollView
          showsVerticalScrollIndicator={false}
          style={UpdateTeacherStyles.scrollContainer}
        >
          {/* Search / Select Teacher */}
          <View style={UpdateTeacherStyles.formCard}>
            <Text style={UpdateTeacherStyles.sectionTitle}>Select or Search Teacher</Text>

            {teacherOptions.length > 0 && !teacherFound && (
              <View style={UpdateTeacherStyles.fieldGroup}>
                <Text style={UpdateTeacherStyles.label}>Quick Select Teacher</Text>
                <DropdownComponent
                  data={teacherOptions}
                  placeholder="Choose teacher from directory"
                  value={selectedTeacherId}
                  onChange={(val) => {
                    setSelectedTeacherId(val);
                    handleSearchTeacher(val);
                  }}
                  disable={isSearching}
                />
              </View>
            )}

            <View style={UpdateTeacherStyles.fieldGroup}>
              <Text style={UpdateTeacherStyles.label}>Username or User ID</Text>
              <View style={UpdateTeacherStyles.searchContainer}>
                <TextInput
                  style={UpdateTeacherStyles.searchInput}
                  placeholder="Enter username (e.g. shiv) or user ID"
                  placeholderTextColor="#999"
                  value={searchQuery}
                  onChangeText={setSearchQuery}
                  autoCapitalize="none"
                  editable={!isSearching && !teacherFound}
                />
              </View>
            </View>

            <View style={UpdateTeacherStyles.searchButtonContainer}>
              {!teacherFound ? (
                <TouchableOpacity
                  style={[UpdateTeacherStyles.button, UpdateTeacherStyles.searchButton]}
                  onPress={() => handleSearchTeacher()}
                  disabled={isSearching}
                >
                  {isSearching ? (
                    <ActivityIndicator color="white" />
                  ) : (
                    <Text style={UpdateTeacherStyles.searchButtonText}>Load Profile</Text>
                  )}
                </TouchableOpacity>
              ) : (
                <View style={UpdateTeacherStyles.foundContainer}>
                  <Text style={UpdateTeacherStyles.foundText}>
                    ✓ {formData.name || 'Teacher'} ({teacher?.username ? `@${teacher.username}` : `ID ${teacher?.userId}`})
                  </Text>
                  <TouchableOpacity
                    style={[UpdateTeacherStyles.button, UpdateTeacherStyles.clearButton]}
                    onPress={handleClearSearch}
                  >
                    <Text style={UpdateTeacherStyles.clearButtonText}>Change</Text>
                  </TouchableOpacity>
                </View>
              )}
            </View>
          </View>

          {teacherFound && (
            <>
              {/* Profile Image */}
              <View style={UpdateTeacherStyles.imageCard}>
                <View style={UpdateTeacherStyles.imageContainer}>
                  {teacherDispImage ? (
                    <Image
                      source={{ uri: teacherDispImage }}
                      style={UpdateTeacherStyles.profileImage}
                    />
                  ) : (
                    <View style={UpdateTeacherStyles.imagePlaceholder}>
                      <Camera color="#999" size={40} />
                      <Text style={UpdateTeacherStyles.placeholderText}>No Image</Text>
                    </View>
                  )}
                </View>

                <TouchableOpacity
                  style={UpdateTeacherStyles.uploadButton}
                  onPress={() =>
                    handleImageUpload(async (imageUrl) => {
                      setTeacherImage(imageUrl);
                      const signed = await getImage(imageUrl);
                      setTeacherDispImage(signed);
                    })
                  }
                >
                  <Upload color="white" size={18} />
                  <Text style={UpdateTeacherStyles.uploadButtonText}>Upload Photo</Text>
                </TouchableOpacity>
              </View>

              {/* PERSONAL INFORMATION */}
              <View style={UpdateTeacherStyles.formCard}>
                <Text style={UpdateTeacherStyles.sectionTitle}>Personal Information</Text>

                <View style={UpdateTeacherStyles.fieldGroup}>
                  <Text style={UpdateTeacherStyles.label}>Teacher Name *</Text>
                  <TextInput
                    style={[
                      UpdateTeacherStyles.input,
                      errors.name && UpdateTeacherStyles.inputError,
                    ]}
                    placeholder="Full name"
                    placeholderTextColor="#999"
                    value={formData.name}
                    onChangeText={(v) => updateField('name', v)}
                    editable={!isSaving}
                  />
                  {errors.name && (
                    <Text style={UpdateTeacherStyles.errorText}>{errors.name}</Text>
                  )}
                </View>

                <View style={UpdateTeacherStyles.rowContainer}>
                  <View style={[UpdateTeacherStyles.fieldGroup, UpdateTeacherStyles.flex]}>
                    <Text style={UpdateTeacherStyles.label}>Date of Birth</Text>
                    <DatePickerInput
                      label="Date Of Birth"
                      value={formData.dateOfBirth}
                      onChange={(val) => updateField('dateOfBirth', val)}
                      error={errors.dateOfBirth}
                      placeholder="YYYY-MM-DD"
                      disabled={isSaving}
                    />
                  </View>

                  <View style={[UpdateTeacherStyles.fieldGroup, UpdateTeacherStyles.flex]}>
                    <Text style={UpdateTeacherStyles.label}>Social Category</Text>
                    <DropdownComponent
                      data={SOCIAL_CATEGORY_OPTIONS}
                      placeholder="Select Category"
                      value={formData.socialCategory}
                      onChange={(val) => updateField('socialCategory', val)}
                      disable={isSaving}
                    />
                  </View>
                </View>

                <View style={UpdateTeacherStyles.rowContainer}>
                  <View style={[UpdateTeacherStyles.fieldGroup, UpdateTeacherStyles.flex]}>
                    <Text style={UpdateTeacherStyles.label}>Gender</Text>
                    <DropdownComponent
                      data={GENDER_OPTIONS}
                      placeholder="Select Gender"
                      value={formData.gender}
                      onChange={(val) => updateField('gender', val)}
                      disable={isSaving}
                    />
                  </View>

                  <View style={[UpdateTeacherStyles.fieldGroup, UpdateTeacherStyles.flex]}>
                    <Text style={UpdateTeacherStyles.label}>Religion</Text>
                    <TextInput
                      style={UpdateTeacherStyles.input}
                      placeholder="Hindu / Muslim / etc."
                      placeholderTextColor="#999"
                      value={formData.religion}
                      onChangeText={(v) => updateField('religion', v)}
                      editable={!isSaving}
                    />
                  </View>
                </View>

                <View style={UpdateTeacherStyles.fieldGroup}>
                  <Text style={UpdateTeacherStyles.label}>PAN Number</Text>
                  <TextInput
                    style={[
                      UpdateTeacherStyles.input,
                      errors.panNumber && UpdateTeacherStyles.inputError,
                    ]}
                    placeholder="ABCDE1234F"
                    placeholderTextColor="#999"
                    maxLength={10}
                    autoCapitalize="characters"
                    value={formData.panNumber}
                    onChangeText={(v) => updateField('panNumber', v.toUpperCase())}
                    editable={!isSaving}
                  />
                  {errors.panNumber && (
                    <Text style={UpdateTeacherStyles.errorText}>{errors.panNumber}</Text>
                  )}
                </View>

                <View style={UpdateTeacherStyles.fieldGroup}>
                  <Text style={UpdateTeacherStyles.label}>Aadhaar Number</Text>
                  <TextInput
                    style={[
                      UpdateTeacherStyles.input,
                      errors.aadhaarNumber && UpdateTeacherStyles.inputError,
                    ]}
                    placeholder="12-digit number"
                    placeholderTextColor="#999"
                    keyboardType="numeric"
                    maxLength={12}
                    value={formData.aadhaarNumber}
                    onChangeText={(v) =>
                      updateField('aadhaarNumber', v.replace(/[^0-9]/g, ''))
                    }
                    editable={!isSaving}
                  />
                  {errors.aadhaarNumber && (
                    <Text style={UpdateTeacherStyles.errorText}>
                      {errors.aadhaarNumber}
                    </Text>
                  )}
                </View>

                <View style={UpdateTeacherStyles.fieldGroup}>
                  <Text style={UpdateTeacherStyles.label}>Father's Name</Text>
                  <TextInput
                    style={UpdateTeacherStyles.input}
                    placeholder="Father name"
                    placeholderTextColor="#999"
                    value={formData.fatherName}
                    onChangeText={(v) => updateField('fatherName', v)}
                    editable={!isSaving}
                  />
                </View>

                <View style={UpdateTeacherStyles.fieldGroup}>
                  <Text style={UpdateTeacherStyles.label}>Mother's Name</Text>
                  <TextInput
                    style={UpdateTeacherStyles.input}
                    placeholder="Mother name"
                    placeholderTextColor="#999"
                    value={formData.motherName}
                    onChangeText={(v) => updateField('motherName', v)}
                    editable={!isSaving}
                  />
                </View>

                <View style={UpdateTeacherStyles.rowContainer}>
                  <View style={[UpdateTeacherStyles.fieldGroup, UpdateTeacherStyles.flex]}>
                    <Text style={UpdateTeacherStyles.label}>Marital Status</Text>
                    <DropdownComponent
                      data={MARITAL_STATUS_OPTIONS}
                      placeholder="Select Status"
                      value={formData.maritalStatus}
                      onChange={(val) => updateField('maritalStatus', val)}
                      disable={isSaving}
                    />
                  </View>

                  <View style={[UpdateTeacherStyles.fieldGroup, UpdateTeacherStyles.flex]}>
                    <Text style={UpdateTeacherStyles.label}>Blood Group</Text>
                    <DropdownComponent
                      data={BLOOD_GROUP_OPTIONS}
                      placeholder="Select Group"
                      value={formData.bloodGroup}
                      onChange={(val) => updateField('bloodGroup', val)}
                      disable={isSaving}
                    />
                  </View>
                </View>

                <View style={UpdateTeacherStyles.fieldGroup}>
                  <Text style={UpdateTeacherStyles.label}>Email</Text>
                  <TextInput
                    style={[
                      UpdateTeacherStyles.input,
                      errors.email && UpdateTeacherStyles.inputError,
                    ]}
                    placeholder="example@domain.com"
                    placeholderTextColor="#999"
                    keyboardType="email-address"
                    autoCapitalize="none"
                    value={formData.email}
                    onChangeText={(v) => updateField('email', v)}
                    editable={!isSaving}
                  />
                  {errors.email && (
                    <Text style={UpdateTeacherStyles.errorText}>{errors.email}</Text>
                  )}
                </View>

                <Text style={UpdateTeacherStyles.sectionTitle}>
                  Appointment & Posting Details
                </Text>

                <View style={UpdateTeacherStyles.fieldGroup}>
                  <Text style={UpdateTeacherStyles.label}>BPSC Roll Number</Text>
                  <TextInput
                    style={UpdateTeacherStyles.input}
                    placeholder="BPSC2023456"
                    placeholderTextColor="#999"
                    value={formData.bpscRollNumber}
                    onChangeText={(v) => updateField('bpscRollNumber', v)}
                    editable={!isSaving}
                  />
                </View>

                <View style={UpdateTeacherStyles.fieldGroup}>
                  <Text style={UpdateTeacherStyles.label}>Nature of Appointment</Text>
                  <TextInput
                    style={UpdateTeacherStyles.input}
                    placeholder="School Teacher (BPSC)"
                    placeholderTextColor="#999"
                    value={formData.natureOfAppointment}
                    onChangeText={(v) => updateField('natureOfAppointment', v)}
                    editable={!isSaving}
                  />
                </View>

                <View style={UpdateTeacherStyles.rowContainer}>
                  <View style={[UpdateTeacherStyles.fieldGroup, UpdateTeacherStyles.flex]}>
                    <Text style={UpdateTeacherStyles.label}>Teacher Type</Text>
                    <TextInput
                      style={UpdateTeacherStyles.input}
                      placeholder="TRE-2 / PRT"
                      placeholderTextColor="#999"
                      value={formData.teacherType}
                      onChangeText={(v) => updateField('teacherType', v)}
                      editable={!isSaving}
                    />
                  </View>

                  <View style={[UpdateTeacherStyles.fieldGroup, UpdateTeacherStyles.flex]}>
                    <Text style={UpdateTeacherStyles.label}>Date of Joining</Text>
                    <DatePickerInput
                      label="Date of Joining"
                      value={formData.dateOfJoiningService}
                      onChange={(val) => updateField('dateOfJoiningService', val)}
                      error={errors.dateOfJoiningService}
                      placeholder="YYYY-MM-DD"
                      disabled={isSaving}
                    />
                  </View>
                </View>

                <View style={UpdateTeacherStyles.rowContainer}>
                  <View style={[UpdateTeacherStyles.fieldGroup, UpdateTeacherStyles.flex]}>
                    <Text style={UpdateTeacherStyles.label}>Class Category</Text>
                    <TextInput
                      style={UpdateTeacherStyles.input}
                      placeholder="GT (11-12)"
                      placeholderTextColor="#999"
                      value={formData.classCategory}
                      onChangeText={(v) => updateField('classCategory', v)}
                      editable={!isSaving}
                    />
                  </View>

                  <View style={[UpdateTeacherStyles.fieldGroup, UpdateTeacherStyles.flex]}>
                    <Text style={UpdateTeacherStyles.label}>Appointed Subject</Text>
                    <TextInput
                      style={UpdateTeacherStyles.input}
                      placeholder="Mathematics"
                      placeholderTextColor="#999"
                      value={formData.appointedSubject}
                      onChangeText={(v) => updateField('appointedSubject', v)}
                      editable={!isSaving}
                    />
                  </View>
                </View>

                <View style={UpdateTeacherStyles.fieldGroup}>
                  <Text style={UpdateTeacherStyles.label}>Posting District</Text>
                  <TextInput
                    style={UpdateTeacherStyles.input}
                    placeholder="District"
                    placeholderTextColor="#999"
                    value={formData.postingDistrict}
                    onChangeText={(v) => updateField('postingDistrict', v)}
                    editable={!isSaving}
                  />
                </View>

                <View style={UpdateTeacherStyles.fieldGroup}>
                  <Text style={UpdateTeacherStyles.label}>Posting Block</Text>
                  <TextInput
                    style={UpdateTeacherStyles.input}
                    placeholder="Block"
                    placeholderTextColor="#999"
                    value={formData.postingBlock}
                    onChangeText={(v) => updateField('postingBlock', v)}
                    editable={!isSaving}
                  />
                </View>

                <View style={UpdateTeacherStyles.fieldGroup}>
                  <Text style={UpdateTeacherStyles.label}>Cluster</Text>
                  <TextInput
                    style={UpdateTeacherStyles.input}
                    placeholder="Cluster-A"
                    placeholderTextColor="#999"
                    value={formData.cluster}
                    onChangeText={(v) => updateField('cluster', v)}
                    editable={!isSaving}
                  />
                </View>

                <View style={UpdateTeacherStyles.fieldGroup}>
                  <Text style={UpdateTeacherStyles.label}>School Name</Text>
                  <TextInput
                    style={UpdateTeacherStyles.input}
                    placeholder="School name"
                    placeholderTextColor="#999"
                    value={formData.schoolName}
                    onChangeText={(v) => updateField('schoolName', v)}
                    editable={!isSaving}
                  />
                </View>

                <View style={UpdateTeacherStyles.rowContainer}>
                  <View style={[UpdateTeacherStyles.fieldGroup, UpdateTeacherStyles.flex]}>
                    <Text style={UpdateTeacherStyles.label}>Appointment Level</Text>
                    <TextInput
                      style={UpdateTeacherStyles.input}
                      placeholder="Secondary"
                      placeholderTextColor="#999"
                      value={formData.appointmentLevel}
                      onChangeText={(v) => updateField('appointmentLevel', v)}
                      editable={!isSaving}
                    />
                  </View>

                  <View style={[UpdateTeacherStyles.fieldGroup, UpdateTeacherStyles.flex]}>
                    <Text style={UpdateTeacherStyles.label}>Appointing Authority</Text>
                    <TextInput
                      style={UpdateTeacherStyles.input}
                      placeholder="BPSC"
                      placeholderTextColor="#999"
                      value={formData.appointingAuthority}
                      onChangeText={(v) => updateField('appointingAuthority', v)}
                      editable={!isSaving}
                    />
                  </View>
                </View>

                <View style={UpdateTeacherStyles.rowContainer}>
                  <View style={[UpdateTeacherStyles.fieldGroup, UpdateTeacherStyles.flex]}>
                    <Text style={UpdateTeacherStyles.label}>Current School Joining</Text>
                    <DatePickerInput
                      label="Current Joining"
                      value={formData.currentSchoolJoiningDate}
                      onChange={(val) => updateField('currentSchoolJoiningDate', val)}
                      error={errors.currentSchoolJoiningDate}
                      placeholder="YYYY-MM-DD"
                      disabled={isSaving}
                    />
                  </View>

                  <View style={[UpdateTeacherStyles.fieldGroup, UpdateTeacherStyles.flex]}>
                    <Text style={UpdateTeacherStyles.label}>Appointment Category</Text>
                    <TextInput
                      style={UpdateTeacherStyles.input}
                      placeholder="Regular"
                      placeholderTextColor="#999"
                      value={formData.appointmentCategory}
                      onChangeText={(v) => updateField('appointmentCategory', v)}
                      editable={!isSaving}
                    />
                  </View>
                </View>

                <Text style={UpdateTeacherStyles.sectionTitle}>Contact & Address Details</Text>

                <View style={UpdateTeacherStyles.fieldGroup}>
                  <Text style={UpdateTeacherStyles.label}>Mobile Number</Text>
                  <TextInput
                    style={[
                      UpdateTeacherStyles.input,
                      errors.mobileNumber && UpdateTeacherStyles.inputError,
                    ]}
                    placeholder="10-digit number"
                    placeholderTextColor="#999"
                    keyboardType="phone-pad"
                    maxLength={10}
                    value={formData.mobileNumber}
                    onChangeText={(v) =>
                      updateField('mobileNumber', v.replace(/[^0-9]/g, ''))
                    }
                    editable={!isSaving}
                  />
                  {errors.mobileNumber && (
                    <Text style={UpdateTeacherStyles.errorText}>
                      {errors.mobileNumber}
                    </Text>
                  )}
                </View>

                <View style={UpdateTeacherStyles.fieldGroup}>
                  <Text style={UpdateTeacherStyles.label}>Permanent Address Line 1</Text>
                  <TextInput
                    style={[UpdateTeacherStyles.input, UpdateTeacherStyles.multilineInput]}
                    placeholder="House no, street, village"
                    placeholderTextColor="#999"
                    multiline
                    numberOfLines={3}
                    value={formData.permanentAddressLine1}
                    onChangeText={(v) => updateField('permanentAddressLine1', v)}
                    editable={!isSaving}
                  />
                </View>

                <View style={UpdateTeacherStyles.rowContainer}>
                  <View style={[UpdateTeacherStyles.fieldGroup, UpdateTeacherStyles.flex]}>
                    <Text style={UpdateTeacherStyles.label}>Permanent District</Text>
                    <TextInput
                      style={UpdateTeacherStyles.input}
                      placeholder="District"
                      placeholderTextColor="#999"
                      value={formData.permanentDistrict}
                      onChangeText={(v) => updateField('permanentDistrict', v)}
                      editable={!isSaving}
                    />
                  </View>
                  <View style={[UpdateTeacherStyles.fieldGroup, UpdateTeacherStyles.flex]}>
                    <Text style={UpdateTeacherStyles.label}>Permanent Pin Code</Text>
                    <TextInput
                      style={[
                        UpdateTeacherStyles.input,
                        errors.permanentPinCode && UpdateTeacherStyles.inputError,
                      ]}
                      placeholder="6-digit PIN"
                      placeholderTextColor="#999"
                      keyboardType="numeric"
                      maxLength={6}
                      value={formData.permanentPinCode}
                      onChangeText={(v) =>
                        updateField('permanentPinCode', v.replace(/[^0-9]/g, ''))
                      }
                      editable={!isSaving}
                    />
                    {errors.permanentPinCode && (
                      <Text style={UpdateTeacherStyles.errorText}>
                        {errors.permanentPinCode}
                      </Text>
                    )}
                  </View>
                </View>

                <View style={UpdateTeacherStyles.fieldGroup}>
                  <Text style={UpdateTeacherStyles.label}>Permanent State</Text>
                  <TextInput
                    style={UpdateTeacherStyles.input}
                    placeholder="Bihar"
                    placeholderTextColor="#999"
                    value={formData.permanentState}
                    onChangeText={(v) => updateField('permanentState', v)}
                    editable={!isSaving}
                  />
                </View>

                <TouchableOpacity
                  style={{ marginBottom: 14, alignSelf: 'flex-start' }}
                  onPress={copyPermanentToCurrent}
                  disabled={isSaving}
                >
                  <Text style={{ color: '#0A5ED7', fontWeight: '600', fontSize: 13 }}>
                    Copy Permanent Address to Current Address
                  </Text>
                </TouchableOpacity>

                <View style={UpdateTeacherStyles.fieldGroup}>
                  <Text style={UpdateTeacherStyles.label}>Current Address Line 1</Text>
                  <TextInput
                    style={[UpdateTeacherStyles.input, UpdateTeacherStyles.multilineInput]}
                    placeholder="Teacher Quarter, School Campus"
                    placeholderTextColor="#999"
                    multiline
                    numberOfLines={3}
                    value={formData.currentAddressLine1}
                    onChangeText={(v) => updateField('currentAddressLine1', v)}
                    editable={!isSaving}
                  />
                </View>

                <View style={UpdateTeacherStyles.rowContainer}>
                  <View style={[UpdateTeacherStyles.fieldGroup, UpdateTeacherStyles.flex]}>
                    <Text style={UpdateTeacherStyles.label}>Current District</Text>
                    <TextInput
                      style={UpdateTeacherStyles.input}
                      placeholder="District"
                      placeholderTextColor="#999"
                      value={formData.currentDistrict}
                      onChangeText={(v) => updateField('currentDistrict', v)}
                      editable={!isSaving}
                    />
                  </View>
                  <View style={[UpdateTeacherStyles.fieldGroup, UpdateTeacherStyles.flex]}>
                    <Text style={UpdateTeacherStyles.label}>Current Pin Code</Text>
                    <TextInput
                      style={[
                        UpdateTeacherStyles.input,
                        errors.currentPinCode && UpdateTeacherStyles.inputError,
                      ]}
                      placeholder="6-digit PIN"
                      placeholderTextColor="#999"
                      keyboardType="numeric"
                      maxLength={6}
                      value={formData.currentPinCode}
                      onChangeText={(v) =>
                        updateField('currentPinCode', v.replace(/[^0-9]/g, ''))
                      }
                      editable={!isSaving}
                    />
                    {errors.currentPinCode && (
                      <Text style={UpdateTeacherStyles.errorText}>
                        {errors.currentPinCode}
                      </Text>
                    )}
                  </View>
                </View>

                <View style={UpdateTeacherStyles.fieldGroup}>
                  <Text style={UpdateTeacherStyles.label}>Current State</Text>
                  <TextInput
                    style={UpdateTeacherStyles.input}
                    placeholder="Bihar"
                    placeholderTextColor="#999"
                    value={formData.currentState}
                    onChangeText={(v) => updateField('currentState', v)}
                    editable={!isSaving}
                  />
                </View>
              </View>

              {/* Action Buttons */}
              <View style={UpdateTeacherStyles.buttonContainer}>
                <TouchableOpacity
                  style={[UpdateTeacherStyles.button, UpdateTeacherStyles.cancelButton]}
                  onPress={handleCancel}
                  disabled={isSaving}
                >
                  <Text style={UpdateTeacherStyles.cancelButtonText}>Cancel</Text>
                </TouchableOpacity>

                <TouchableOpacity
                  style={[UpdateTeacherStyles.button, UpdateTeacherStyles.submitButton]}
                  onPress={handleSave}
                  disabled={isSaving}
                >
                  <Text style={UpdateTeacherStyles.submitButtonText}>
                    {isSaving ? 'Saving...' : 'Update Profile'}
                  </Text>
                </TouchableOpacity>
              </View>
            </>
          )}

          {!teacherFound && !isSearching && (
            <View style={UpdateTeacherStyles.emptyStateContainer}>
              <Text style={UpdateTeacherStyles.emptyStateText}>
                Select a teacher above or search by Username / User ID to edit their full profile
              </Text>
            </View>
          )}
        </ScrollView>
      </KeyboardAvoidingView>
    </View>
  );
}
