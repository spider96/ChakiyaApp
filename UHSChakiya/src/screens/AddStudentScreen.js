import React, { useState, useEffect, useContext } from 'react';
import { AuthContext } from '../auth/AuthContext';
import {
  View,
  ScrollView,
  Text,
  TextInput,
  TouchableOpacity,
  KeyboardAvoidingView,
  Platform,
  Image,
  Alert,
} from 'react-native';

import useSchoolStudents from '../services/studentService';
import AddStudentStyles from '../style/AddStudentStyles';
import SubHeader from '../components/SubHeader';
import DropdownComponent from '../components/Dropdown';
import { getImage } from '../services/MediaService';
import { handleImageUpload } from '../utils/utils';
import useSchoolClasses from '../services/classService';
import DatePickerInput from '../components/DatePickerInput';
import { getEffectiveSchoolId } from '../constants/config';

const GENDER_OPTIONS = [
  { label: 'Male', value: 'MALE' },
  { label: 'Female', value: 'FEMALE' },
  { label: 'Other', value: 'OTHER' },
];

const CATEGORY_OPTIONS = [
  { label: 'General', value: 'GEN' },
  { label: 'OBC', value: 'OBC' },
  { label: 'EBC', value: 'EBC' },
  { label: 'SC', value: 'SC' },
  { label: 'ST', value: 'ST' },
];

const RELIGION_OPTIONS = [
  { label: 'Hindu', value: 'Hindu' },
  { label: 'Muslim', value: 'Muslim' },
  { label: 'Sikh', value: 'Sikh' },
  { label: 'Christian', value: 'Christian' },
  { label: 'Other', value: 'Other' },
];

const getInitialStudent = (schoolId) => ({
  schoolId: schoolId || null,
  aadhar: true,
  aadharNumber: '',
  image: null,
  name: '',
  dateOfBirth: '',
  fatherName: '',
  motherName: '',
  gender: '',
  socialCategory: '',
  religion: '',
  studentAddress: '',
  mobileNumber: '',
  email: '',
  session: '',
  district: '',
  block: '',
  school: 'UHS Chakiya',
  schoolName: '',
  schoolClassId: '',
  className: '',
  section: '',
  admissionNumber: '',
  dateOfAdmission: '',
  rollNumber: '',
  accountNo: '',
  accountHolderName: '',
  studentBankName: '',
  ifsc: '',
  active: true,
});

const normalizeId = (value) => {
  if (value === null || value === undefined || value === '') return '';
  const asNumber = Number(value);
  return Number.isNaN(asNumber) ? value : asNumber;
};

const extractErrorMsg = (error, fallback) => {
  const data = error?.response?.data;
  if (data?.errors && typeof data.errors === 'object') {
    const first = Object.values(data.errors)[0];
    if (first) return String(first);
  }
  return data?.message || fallback;
};

export default function AddStudentScreen({ navigation, route }) {
  const { getSchoolClasses } = useSchoolClasses();
  const {
    addStudent,
    updateStudent,
    enrollStudent,
    updateStudentRollNumber,
    promoteStudentEnrollment,
  } = useSchoolStudents();
  const { user } = useContext(AuthContext);
  const effectiveSchoolId = getEffectiveSchoolId(user);
  const isAdmin = user?.role === 'ROLE_ADMIN';

  const existingStudent = route?.params?.student || null;
  const isEditMode = Boolean(existingStudent);

  const [student, setStudent] = useState(getInitialStudent(effectiveSchoolId));
  const [errors, setErrors] = useState({});
  const [loading, setLoading] = useState(false);
  const academicFieldsDisabled = isEditMode || loading;
  const [studentImage, setStudentImage] = useState(null);
  const [schoolClasses, setSchoolClasses] = useState(null);
  const [sessions, setSessions] = useState([]);
  const [classes, setClasses] = useState([]);
  const [sections, setSections] = useState([]);

  // Edit-mode enrollment/promotion state
  const [editRollNumber, setEditRollNumber] = useState('');
  const [promoSession, setPromoSession] = useState('');
  const [promoClassName, setPromoClassName] = useState('');
  const [promoClassId, setPromoClassId] = useState('');
  const [promoRollNumber, setPromoRollNumber] = useState('');
  const [promoSaving, setPromoSaving] = useState(false);

  useEffect(() => {
    if (!existingStudent) {
      return;
    }

    const sectionId = normalizeId(
      existingStudent.schoolClassId || existingStudent.sectionId || ''
    );
    setStudent((prev) => ({
      ...prev,
      ...existingStudent,
      aadhar: existingStudent.aadhar !== undefined ? existingStudent.aadhar : true,
      aadharNumber: existingStudent.aadharNumber || '',
      email: existingStudent.email || '',
      schoolId: existingStudent.schoolId || effectiveSchoolId,
      session: existingStudent.session || existingStudent.academicYear || '',
      school: existingStudent.school || existingStudent.schoolName || prev.school,
      schoolName: existingStudent.schoolName || existingStudent.school || '',
      schoolClassId: sectionId,
      section: sectionId || existingStudent.section || '',
    }));
    setEditRollNumber(existingStudent.rollNumber || '');
    setPromoSession(existingStudent.academicYear || '');

    if (existingStudent.image) {
      getImage(existingStudent.image)
        .then(setStudentImage)
        .catch(() => setStudentImage(null));
    }
  }, [existingStudent, effectiveSchoolId]);

  useEffect(() => {
    if (!isEditMode || !schoolClasses || !student.session || !student.className) {
      return;
    }

    setStudent((prev) => {
      const hasValidId = schoolClasses.some(
        (item) =>
          item.academicYear === prev.session &&
          item.className === prev.className &&
          String(item.id) === String(prev.schoolClassId)
      );

      if (hasValidId) return prev;

      const matchedBySection = schoolClasses.find(
        (item) =>
          item.academicYear === prev.session &&
          item.className === prev.className &&
          String(item.section) === String(existingStudent?.section)
      );

      if (!matchedBySection) return prev;

      const resolvedId = normalizeId(matchedBySection.id);
      return {
        ...prev,
        schoolClassId: resolvedId,
        section: resolvedId,
      };
    });
  }, [isEditMode, schoolClasses, student.session, student.className, existingStudent]);

  useEffect(() => {
    const loadSchoolClasses = async () => {
      setLoading(true);
      try {
        const response = await getSchoolClasses();
        setSchoolClasses(response || []);
      } catch (error) {
        console.error('Failed to load classes:', error);
      } finally {
        setLoading(false);
      }
    };
    loadSchoolClasses();
  }, [getSchoolClasses]);

  useEffect(() => {
    if (schoolClasses && schoolClasses.length > 0) {
      const uniqueYears = [...new Set(schoolClasses.map((item) => item.academicYear))];
      setSessions(uniqueYears.map((year) => ({ label: year, value: year })));
    }
  }, [schoolClasses]);

  useEffect(() => {
    if (!student.session || !schoolClasses) {
      setClasses([]);
      return;
    }

    const filtered = schoolClasses
      .filter((item) => item.academicYear === student.session)
      .map((item) => item.className);

    const uniqueClasses = [...new Set(filtered)].sort().map((cls) => ({
      label: `Class ${cls}`,
      value: cls,
    }));

    setClasses(uniqueClasses);
    setSections([]);
    setStudent((prev) => {
      const classStillValid = uniqueClasses.some((cls) => cls.value === prev.className);
      if (classStillValid) return prev;
      return { ...prev, className: '', section: '', schoolClassId: '' };
    });
  }, [student.session, schoolClasses]);

  useEffect(() => {
    if (!student.className || !schoolClasses) {
      setSections([]);
      return;
    }

    const filteredSections = schoolClasses
      .filter(
        (item) =>
          item.academicYear === student.session &&
          item.className === student.className
      )
      .map((item) => ({
        label: `Section ${item.section}`,
        value: item.id,
      }));

    setSections(filteredSections);
    setStudent((prev) => {
      const currentSectionId = prev.schoolClassId || prev.section;
      const sectionStillValid = filteredSections.some(
        (item) => String(item.value) === String(currentSectionId)
      );
      if (sectionStillValid) {
        return { ...prev, section: currentSectionId, schoolClassId: currentSectionId };
      }
      return { ...prev, section: '', schoolClassId: '' };
    });
  }, [student.className, student.session, schoolClasses]);

  const promoClasses =
    schoolClasses && promoSession
      ? [...new Set(schoolClasses.filter((c) => c.academicYear === promoSession).map((c) => c.className))]
          .sort()
          .map((cls) => ({ label: `Class ${cls}`, value: cls }))
      : [];

  const promoSections =
    schoolClasses && promoSession && promoClassName
      ? schoolClasses
          .filter((c) => c.academicYear === promoSession && c.className === promoClassName)
          .map((c) => ({ label: `Section ${c.section}`, value: c.id }))
      : [];

  const updateField = (field, value) => {
    setStudent((prev) => ({
      ...prev,
      [field]: value,
    }));
    if (errors[field]) {
      setErrors((prev) => ({
        ...prev,
        [field]: '',
      }));
    }
  };

  const validateForm = () => {
    const newErrors = {};

    if (!student.name?.trim()) newErrors.name = 'Student name is required';
    if (!student.fatherName?.trim()) newErrors.fatherName = "Father's name is required";
    if (!student.motherName?.trim()) newErrors.motherName = "Mother's name is required";

    if (!student.mobileNumber?.trim()) {
      newErrors.mobileNumber = 'Mobile number is required';
    } else if (!/^[0-9]{10}$/.test(student.mobileNumber.trim())) {
      newErrors.mobileNumber = 'Mobile number must be 10 digits';
    }

    if (student.email?.trim() && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(student.email.trim())) {
      newErrors.email = 'Please enter a valid email address';
    }

    if (student.aadharNumber?.trim() && !/^[0-9]{12}$/.test(student.aadharNumber.trim())) {
      newErrors.aadharNumber = 'Aadhaar number must be 12 digits';
    }

    if (!student.studentAddress?.trim()) newErrors.studentAddress = 'Address is required';
    if (!student.dateOfBirth) newErrors.dateOfBirth = 'Date of birth is required';
    if (!student.gender?.trim()) newErrors.gender = 'Gender is required';
    if (!student.dateOfAdmission) newErrors.dateOfAdmission = 'Admission date is required';
    if (!student.admissionNumber?.trim()) newErrors.admissionNumber = 'Admission number is required';

    if (!isEditMode) {
      if (!student.session) newErrors.session = 'Session is required';
      if (!student.className?.trim()) newErrors.className = 'Class is required';
      if (!student.schoolClassId) newErrors.section = 'Section is required';
      if (!student.rollNumber?.trim()) newErrors.rollNumber = 'Roll number is required';
    }

    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  };

  const handleSave = async () => {
    if (!validateForm()) {
      Alert.alert('Validation Error', 'Please fill all required fields correctly.');
      return;
    }

    setLoading(true);
    try {
      const payload = {
        schoolId: effectiveSchoolId,
        name: student.name,
        aadhar: Boolean(student.aadharNumber?.trim()),
        aadharNumber: student.aadharNumber,
        dateOfBirth: student.dateOfBirth,
        fatherName: student.fatherName,
        motherName: student.motherName,
        gender: student.gender,
        socialCategory: student.socialCategory,
        religion: student.religion,
        studentAddress: student.studentAddress,
        district: student.district,
        block: student.block,
        mobileNumber: student.mobileNumber,
        email: student.email,
        image: student.image,
        admissionNumber: student.admissionNumber,
        dateOfAdmission: student.dateOfAdmission,
        schoolClassId: !isEditMode && student.schoolClassId ? Number(student.schoolClassId) : null,
        rollNumber: !isEditMode ? student.rollNumber : null,
        accountNo: student.accountNo,
        accountHolderName: student.accountHolderName,
        studentBankName: student.studentBankName,
        ifsc: student.ifsc,
        active: existingStudent?.active ?? true,
      };

      if (isEditMode) {
        await updateStudent(existingStudent?.id || existingStudent?.studentId, payload);
        Alert.alert('Success', 'Student updated successfully');
      } else {
        await addStudent(payload);
        Alert.alert('Success', 'Student added successfully');
      }
      navigation.pop();
    } catch (error) {
      const msg = extractErrorMsg(
        error,
        isEditMode
          ? 'Failed to update student. Please try again.'
          : 'Failed to add student. Please try again.'
      );
      setErrors({ submit: msg });
      Alert.alert('Error', msg);
    } finally {
      setLoading(false);
    }
  };

  const handleUpdateRollNumber = async () => {
    if (!existingStudent?.studentClassId) {
      Alert.alert('Info', 'Student has no active class enrollment yet. Use Enroll/Promote below.');
      return;
    }
    if (!editRollNumber.trim()) {
      Alert.alert('Validation', 'Please enter a roll number');
      return;
    }
    try {
      setPromoSaving(true);
      await updateStudentRollNumber(existingStudent.studentClassId, editRollNumber.trim());
      Alert.alert('Success', 'Roll number updated successfully');
      navigation.pop();
    } catch (error) {
      Alert.alert('Error', extractErrorMsg(error, 'Failed to update roll number'));
    } finally {
      setPromoSaving(false);
    }
  };

  const handlePromoteOrEnroll = async () => {
    if (!promoClassId) {
      Alert.alert('Validation', 'Please select target Session, Class, and Section.');
      return;
    }
    try {
      setPromoSaving(true);
      const req = {
        studentId: existingStudent.id,
        schoolClassId: Number(promoClassId),
        rollNumber: promoRollNumber.trim() || null,
      };
      if (existingStudent.studentClassId) {
        await promoteStudentEnrollment(existingStudent.studentClassId, req);
        Alert.alert('Success', 'Student promoted/transferred to new class!');
      } else {
        await enrollStudent(req);
        Alert.alert('Success', 'Student enrolled in class!');
      }
      navigation.pop();
    } catch (error) {
      Alert.alert('Error', extractErrorMsg(error, 'Failed to update enrollment'));
    } finally {
      setPromoSaving(false);
    }
  };

  const handleCancel = () => {
    navigation.pop();
  };

  const removeImage = () => {
    setStudentImage(null);
    setStudent((prev) => ({ ...prev, image: null }));
  };

  return (
    <View style={AddStudentStyles.safeArea}>
      <KeyboardAvoidingView
        behavior={Platform.OS === 'ios' ? 'padding' : 'height'}
        style={AddStudentStyles.container}
      >
        <SubHeader title={isEditMode ? 'Edit Student' : 'Add Student'} />

        <ScrollView
          style={AddStudentStyles.scrollContainer}
          contentContainerStyle={AddStudentStyles.scrollContentContainer}
          showsVerticalScrollIndicator={false}
        >
          <View style={AddStudentStyles.infoBox}>
            <Text style={AddStudentStyles.infoText}>
              ℹ️ All fields marked with * are required
            </Text>
          </View>

          {/* Image Upload Card */}
          <View style={AddStudentStyles.formCard}>
            <Text style={AddStudentStyles.sectionTitle}>📸 Student Photo</Text>

            {studentImage ? (
              <View style={AddStudentStyles.imagePreviewContainer}>
                <Image
                  source={{ uri: studentImage }}
                  style={AddStudentStyles.imagePreview}
                />
                <TouchableOpacity
                  style={AddStudentStyles.removeImageButton}
                  onPress={removeImage}
                >
                  <Text style={AddStudentStyles.removeImageText}>✕ Remove</Text>
                </TouchableOpacity>
              </View>
            ) : (
              <TouchableOpacity
                style={AddStudentStyles.uploadButton}
                onPress={() =>
                  handleImageUpload(async (imageUrl) => {
                    try {
                      const displayUri = await getImage(imageUrl);
                      setStudentImage(displayUri);
                      setStudent((prev) => ({
                        ...prev,
                        image: imageUrl,
                      }));
                    } catch (error) {
                      console.error('Error setting image:', error);
                    }
                  })
                }
              >
                <Text style={AddStudentStyles.uploadButtonText}>📁 Upload Photo</Text>
                <Text style={AddStudentStyles.uploadSubtext}>
                  Tap to choose from gallery or camera
                </Text>
              </TouchableOpacity>
            )}
          </View>

          <View style={AddStudentStyles.formCard}>
            <Text style={AddStudentStyles.sectionTitle}>Personal Information</Text>

            <View style={AddStudentStyles.formGroup}>
              <Text style={AddStudentStyles.label}>Aadhaar Number (12 digits)</Text>
              <TextInput
                style={[
                  AddStudentStyles.input,
                  errors.aadharNumber && AddStudentStyles.inputError,
                ]}
                placeholder="Enter 12-digit Aadhaar Number"
                placeholderTextColor="#999"
                keyboardType="numeric"
                maxLength={12}
                value={student.aadharNumber}
                onChangeText={(v) =>
                  updateField('aadharNumber', v.replace(/[^0-9]/g, ''))
                }
                editable={!loading}
              />
              {errors.aadharNumber && (
                <Text style={AddStudentStyles.errorText}>{errors.aadharNumber}</Text>
              )}
            </View>

            <View style={AddStudentStyles.formGroup}>
              <Text style={AddStudentStyles.label}>Student Name *</Text>
              <TextInput
                style={[
                  AddStudentStyles.input,
                  errors.name && AddStudentStyles.inputError,
                ]}
                placeholder="Enter full name"
                placeholderTextColor="#999"
                value={student.name}
                onChangeText={(v) => updateField('name', v)}
                editable={!loading}
              />
              {errors.name && (
                <Text style={AddStudentStyles.errorText}>{errors.name}</Text>
              )}
            </View>

            <View style={AddStudentStyles.formGroup}>
              <Text style={AddStudentStyles.label}>Mother's Name *</Text>
              <TextInput
                style={[
                  AddStudentStyles.input,
                  errors.motherName && AddStudentStyles.inputError,
                ]}
                placeholder="Enter mother's name"
                placeholderTextColor="#999"
                value={student.motherName}
                onChangeText={(v) => updateField('motherName', v)}
                editable={!loading}
              />
              {errors.motherName && (
                <Text style={AddStudentStyles.errorText}>{errors.motherName}</Text>
              )}
            </View>

            <View style={AddStudentStyles.formGroup}>
              <Text style={AddStudentStyles.label}>Father's Name *</Text>
              <TextInput
                style={[
                  AddStudentStyles.input,
                  errors.fatherName && AddStudentStyles.inputError,
                ]}
                placeholder="Enter father's name"
                placeholderTextColor="#999"
                value={student.fatherName}
                onChangeText={(v) => updateField('fatherName', v)}
                editable={!loading}
              />
              {errors.fatherName && (
                <Text style={AddStudentStyles.errorText}>{errors.fatherName}</Text>
              )}
            </View>

            <View style={AddStudentStyles.rowContainer}>
              <View style={[AddStudentStyles.formGroup, AddStudentStyles.halfInput]}>
                <Text style={AddStudentStyles.label}>Gender *</Text>
                <DropdownComponent
                  data={GENDER_OPTIONS}
                  placeholder="Select Gender"
                  value={student.gender}
                  onChange={(val) => updateField('gender', val)}
                  disable={loading}
                  error={errors.gender}
                />
                {errors.gender && (
                  <Text style={AddStudentStyles.errorText}>{errors.gender}</Text>
                )}
              </View>

              <View style={[AddStudentStyles.formGroup, AddStudentStyles.halfInput]}>
                <Text style={AddStudentStyles.label}>Date Of Birth *</Text>
                <DatePickerInput
                  label="Date Of Birth *"
                  value={student.dateOfBirth}
                  onChange={(val) => updateField('dateOfBirth', val)}
                  error={errors.dateOfBirth}
                  placeholder="YYYY-MM-DD"
                  disabled={loading}
                />
              </View>
            </View>

            <View style={AddStudentStyles.rowContainer}>
              <View style={[AddStudentStyles.formGroup, AddStudentStyles.halfInput]}>
                <Text style={AddStudentStyles.label}>Social Category</Text>
                <DropdownComponent
                  data={CATEGORY_OPTIONS}
                  placeholder="Select Category"
                  value={student.socialCategory}
                  onChange={(val) => updateField('socialCategory', val)}
                  disable={loading}
                />
              </View>

              <View style={[AddStudentStyles.formGroup, AddStudentStyles.halfInput]}>
                <Text style={AddStudentStyles.label}>Religion</Text>
                <DropdownComponent
                  data={RELIGION_OPTIONS}
                  placeholder="Select Religion"
                  value={student.religion}
                  onChange={(val) => updateField('religion', val)}
                  disable={loading}
                />
              </View>
            </View>

            <View style={AddStudentStyles.formGroup}>
              <Text style={AddStudentStyles.label}>Mobile Number *</Text>
              <TextInput
                style={[
                  AddStudentStyles.input,
                  errors.mobileNumber && AddStudentStyles.inputError,
                ]}
                placeholder="Enter 10-digit Mobile Number"
                placeholderTextColor="#999"
                keyboardType="phone-pad"
                maxLength={10}
                value={student.mobileNumber}
                onChangeText={(v) =>
                  updateField('mobileNumber', v.replace(/[^0-9]/g, ''))
                }
                editable={!loading}
              />
              {errors.mobileNumber && (
                <Text style={AddStudentStyles.errorText}>{errors.mobileNumber}</Text>
              )}
            </View>

            <View style={AddStudentStyles.formGroup}>
              <Text style={AddStudentStyles.label}>Email</Text>
              <TextInput
                style={[
                  AddStudentStyles.input,
                  errors.email && AddStudentStyles.inputError,
                ]}
                placeholder="Enter Email"
                placeholderTextColor="#999"
                keyboardType="email-address"
                autoCapitalize="none"
                value={student.email}
                onChangeText={(v) => updateField('email', v)}
                editable={!loading}
              />
              {errors.email && (
                <Text style={AddStudentStyles.errorText}>{errors.email}</Text>
              )}
            </View>

            <View style={AddStudentStyles.formGroup}>
              <Text style={AddStudentStyles.label}>Address *</Text>
              <TextInput
                style={[
                  AddStudentStyles.input,
                  errors.studentAddress && AddStudentStyles.inputError,
                  AddStudentStyles.multilineInput,
                ]}
                placeholder="Enter Address"
                placeholderTextColor="#999"
                value={student.studentAddress}
                multiline={true}
                numberOfLines={4}
                onChangeText={(v) => updateField('studentAddress', v)}
                editable={!loading}
              />
              {errors.studentAddress && (
                <Text style={AddStudentStyles.errorText}>{errors.studentAddress}</Text>
              )}
            </View>

            <Text style={[AddStudentStyles.sectionTitle, { marginTop: 24 }]}>
              Academic Information
            </Text>

            <View style={AddStudentStyles.rowContainer}>
              <View style={[AddStudentStyles.formGroup, AddStudentStyles.halfInput]}>
                <Text style={AddStudentStyles.label}>District</Text>
                <TextInput
                  style={AddStudentStyles.input}
                  placeholder="Enter District"
                  placeholderTextColor="#999"
                  value={student.district}
                  onChangeText={(v) => updateField('district', v)}
                  editable={!loading}
                />
              </View>

              <View style={[AddStudentStyles.formGroup, AddStudentStyles.halfInput]}>
                <Text style={AddStudentStyles.label}>Block</Text>
                <TextInput
                  style={AddStudentStyles.input}
                  placeholder="Enter Block"
                  placeholderTextColor="#999"
                  value={student.block}
                  onChangeText={(v) => updateField('block', v)}
                  editable={!loading}
                />
              </View>
            </View>

            <View style={AddStudentStyles.rowContainer}>
              <View style={[AddStudentStyles.formGroup, AddStudentStyles.halfInput]}>
                <Text style={AddStudentStyles.label}>Session *</Text>
                <DropdownComponent
                  data={sessions}
                  placeholder="Select Session"
                  value={student.session}
                  onChange={(val) => updateField('session', val)}
                  disable={academicFieldsDisabled}
                  error={errors.session}
                />
                {errors.session && (
                  <Text style={AddStudentStyles.errorText}>{errors.session}</Text>
                )}
              </View>

              <View style={[AddStudentStyles.formGroup, AddStudentStyles.halfInput]}>
                <Text style={AddStudentStyles.label}>Admission Number *</Text>
                <TextInput
                  style={[
                    AddStudentStyles.input,
                    errors.admissionNumber && AddStudentStyles.inputError,
                    academicFieldsDisabled && AddStudentStyles.disabledInput,
                  ]}
                  placeholder="e.g., 01/2026"
                  placeholderTextColor="#999"
                  value={student.admissionNumber}
                  onChangeText={(v) => updateField('admissionNumber', v)}
                  editable={!academicFieldsDisabled}
                />
                {errors.admissionNumber && (
                  <Text style={AddStudentStyles.errorText}>{errors.admissionNumber}</Text>
                )}
              </View>
            </View>

            <View style={AddStudentStyles.rowContainer}>
              <View style={[AddStudentStyles.formGroup, AddStudentStyles.halfInput]}>
                <Text style={AddStudentStyles.label}>Admission Date *</Text>
                <DatePickerInput
                  label="Admission Date *"
                  value={student.dateOfAdmission}
                  onChange={(val) => updateField('dateOfAdmission', val)}
                  error={errors.dateOfAdmission}
                  placeholder="YYYY-MM-DD"
                  disabled={academicFieldsDisabled}
                />
              </View>

              <View style={[AddStudentStyles.formGroup, AddStudentStyles.halfInput]}>
                <Text style={AddStudentStyles.label}>Class *</Text>
                <DropdownComponent
                  data={classes}
                  placeholder={student.session ? 'Select Class' : 'Select Session First'}
                  value={student.className}
                  onChange={(val) => updateField('className', val)}
                  disable={academicFieldsDisabled || !student.session}
                  error={errors.className}
                />
                {errors.className && (
                  <Text style={AddStudentStyles.errorText}>{errors.className}</Text>
                )}
              </View>
            </View>

            <View style={AddStudentStyles.rowContainer}>
              <View style={[AddStudentStyles.formGroup, AddStudentStyles.halfInput]}>
                <Text style={AddStudentStyles.label}>Section *</Text>
                <DropdownComponent
                  data={sections}
                  placeholder={student.className ? 'Select Section' : 'Select Class First'}
                  value={student.schoolClassId || student.section}
                  onChange={(val) => {
                    updateField('section', val);
                    updateField('schoolClassId', val);
                  }}
                  disable={academicFieldsDisabled || !student.className}
                  error={errors.section}
                />
                {errors.section && (
                  <Text style={AddStudentStyles.errorText}>{errors.section}</Text>
                )}
              </View>

              <View style={[AddStudentStyles.formGroup, AddStudentStyles.halfInput]}>
                <Text style={AddStudentStyles.label}>Roll No *</Text>
                <TextInput
                  style={[
                    AddStudentStyles.input,
                    errors.rollNumber && AddStudentStyles.inputError,
                    academicFieldsDisabled && AddStudentStyles.disabledInput,
                  ]}
                  placeholder="e.g. 25"
                  placeholderTextColor="#999"
                  value={student.rollNumber}
                  onChangeText={(v) => updateField('rollNumber', v)}
                  editable={!academicFieldsDisabled}
                  keyboardType="numeric"
                />
                {errors.rollNumber && (
                  <Text style={AddStudentStyles.errorText}>{errors.rollNumber}</Text>
                )}
              </View>
            </View>

            <Text style={[AddStudentStyles.sectionTitle, { marginTop: 10 }]}>
              Banking Information (Optional)
            </Text>

            <View style={AddStudentStyles.formGroup}>
              <Text style={AddStudentStyles.label}>Account Number</Text>
              <TextInput
                style={AddStudentStyles.input}
                placeholder="Enter account number"
                placeholderTextColor="#999"
                value={student.accountNo}
                onChangeText={(v) => updateField('accountNo', v)}
                editable={!loading}
              />
            </View>

            <View style={AddStudentStyles.formGroup}>
              <Text style={AddStudentStyles.label}>Account Holder Name</Text>
              <TextInput
                style={AddStudentStyles.input}
                placeholder="Enter Account Holder Name"
                placeholderTextColor="#999"
                value={student.accountHolderName}
                onChangeText={(v) => updateField('accountHolderName', v)}
                editable={!loading}
              />
            </View>

            <View style={AddStudentStyles.formGroup}>
              <Text style={AddStudentStyles.label}>Bank Name</Text>
              <TextInput
                style={AddStudentStyles.input}
                placeholder="Enter Bank Name"
                placeholderTextColor="#999"
                value={student.studentBankName}
                onChangeText={(v) => updateField('studentBankName', v)}
                editable={!loading}
              />
            </View>

            <View style={AddStudentStyles.formGroup}>
              <Text style={AddStudentStyles.label}>IFSC</Text>
              <TextInput
                style={AddStudentStyles.input}
                placeholder="Enter IFSC"
                placeholderTextColor="#999"
                autoCapitalize="characters"
                value={student.ifsc}
                onChangeText={(v) => updateField('ifsc', v.toUpperCase())}
                editable={!loading}
              />
            </View>

            {errors.submit && (
              <View style={[AddStudentStyles.infoBox, { backgroundColor: '#ffebee' }]}>
                <Text style={[AddStudentStyles.infoText, { color: '#c62828' }]}>
                  ❌ {errors.submit}
                </Text>
              </View>
            )}

            <View style={AddStudentStyles.buttonContainer}>
              <TouchableOpacity
                style={AddStudentStyles.cancelButton}
                onPress={handleCancel}
                disabled={loading}
              >
                <Text style={AddStudentStyles.cancelButtonText}>Cancel</Text>
              </TouchableOpacity>
              <TouchableOpacity
                style={AddStudentStyles.submitButton}
                onPress={handleSave}
                disabled={loading}
              >
                <Text style={AddStudentStyles.submitButtonText}>
                  {loading ? 'Saving...' : isEditMode ? 'Update Student' : 'Save Student'}
                </Text>
              </TouchableOpacity>
            </View>
          </View>

          {/* Admin-only Enrollment / Roll / Promotion Panel in Edit Mode */}
          {isEditMode && isAdmin && (
            <View style={AddStudentStyles.formCard}>
              <Text style={AddStudentStyles.sectionTitle}>
                Enrollment, Roll Number & Promotion
              </Text>

              {existingStudent?.studentClassId ? (
                <View style={AddStudentStyles.formGroup}>
                  <Text style={AddStudentStyles.label}>Update Current Roll Number</Text>
                  <View style={AddStudentStyles.rowContainer}>
                    <TextInput
                      style={[AddStudentStyles.input, { flex: 1 }]}
                      placeholder="Roll No"
                      value={editRollNumber}
                      onChangeText={setEditRollNumber}
                      editable={!promoSaving}
                    />
                    <TouchableOpacity
                      style={[
                        AddStudentStyles.submitButton,
                        { flex: 0.7, paddingVertical: 12 },
                      ]}
                      onPress={handleUpdateRollNumber}
                      disabled={promoSaving}
                    >
                      <Text style={AddStudentStyles.submitButtonText}>Update Roll</Text>
                    </TouchableOpacity>
                  </View>
                </View>
              ) : null}

              <Text style={[AddStudentStyles.label, { marginTop: 8 }]}>
                {existingStudent?.studentClassId
                  ? 'Promote / Transfer to Another Class'
                  : 'Assign Class Enrollment'}
              </Text>

              <View style={AddStudentStyles.rowContainer}>
                <View style={[AddStudentStyles.formGroup, AddStudentStyles.halfInput]}>
                  <DropdownComponent
                    data={sessions}
                    placeholder="Target Session"
                    value={promoSession}
                    onChange={(val) => {
                      setPromoSession(val);
                      setPromoClassName('');
                      setPromoClassId('');
                    }}
                    disable={promoSaving}
                  />
                </View>
                <View style={[AddStudentStyles.formGroup, AddStudentStyles.halfInput]}>
                  <DropdownComponent
                    data={promoClasses}
                    placeholder="Target Class"
                    value={promoClassName}
                    onChange={(val) => {
                      setPromoClassName(val);
                      setPromoClassId('');
                    }}
                    disable={promoSaving || !promoSession}
                  />
                </View>
              </View>

              <View style={AddStudentStyles.rowContainer}>
                <View style={[AddStudentStyles.formGroup, AddStudentStyles.halfInput]}>
                  <DropdownComponent
                    data={promoSections}
                    placeholder="Target Section"
                    value={promoClassId}
                    onChange={setPromoClassId}
                    disable={promoSaving || !promoClassName}
                  />
                </View>
                <View style={[AddStudentStyles.formGroup, AddStudentStyles.halfInput]}>
                  <TextInput
                    style={AddStudentStyles.input}
                    placeholder="New Roll No"
                    value={promoRollNumber}
                    onChangeText={setPromoRollNumber}
                    editable={!promoSaving}
                  />
                </View>
              </View>

              <TouchableOpacity
                style={AddStudentStyles.submitButton}
                onPress={handlePromoteOrEnroll}
                disabled={promoSaving}
              >
                <Text style={AddStudentStyles.submitButtonText}>
                  {promoSaving
                    ? 'Processing...'
                    : existingStudent?.studentClassId
                    ? 'Promote / Transfer Student'
                    : 'Enroll Student'}
                </Text>
              </TouchableOpacity>
            </View>
          )}
        </ScrollView>
      </KeyboardAvoidingView>
    </View>
  );
}
