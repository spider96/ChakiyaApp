import React, { useState, useEffect, useContext } from 'react';
import {
  View,
  Text,
  TextInput,
  TouchableOpacity,
  ScrollView,
  ActivityIndicator,
  Alert,
  KeyboardAvoidingView,
  Platform,
} from 'react-native';
import SubHeader from '../components/SubHeader';
import DatePickerInput from '../components/DatePickerInput';
import styles from '../style/AddNoticeStyles';
import { AuthContext } from '../auth/AuthContext';
import { getEffectiveSchoolId } from '../constants/config';
import { createNotice, updateNotice, getNoticeById } from '../api/noticeService';

const extractApiErrorMessage = (error, fallback) => {
  const data = error?.response?.data;
  if (data?.errors && typeof data.errors === 'object') {
    const firstErr = Object.values(data.errors)[0];
    if (firstErr) return String(firstErr);
  }
  return data?.message || fallback;
};

export default function AddNoticeScreen({ navigation, route }) {
  const { user } = useContext(AuthContext);
  const schoolId = getEffectiveSchoolId(user);
  const isAdmin = user?.role === 'ROLE_ADMIN';

  const { noticeId, notice: passedNotice } = route?.params || {};
  const editMode = route?.name === 'EDIT_NOTICE' || Boolean(noticeId);

  const [title, setTitle] = useState(passedNotice?.title || '');
  const [shortDescription, setShortDescription] = useState(
    passedNotice?.shortDescription || passedNotice?.short || ''
  );
  const [description, setDescription] = useState(
    passedNotice?.description || passedNotice?.full || ''
  );
  const [validTill, setValidTill] = useState(passedNotice?.validTill || '');
  const [loading, setLoading] = useState(false);
  const [fetching, setFetching] = useState(editMode && Boolean(noticeId) && !passedNotice);

  useEffect(() => {
    if (!editMode || !noticeId) {
      return;
    }

    if (passedNotice) {
      setTitle(passedNotice.title || '');
      setShortDescription(passedNotice.shortDescription || passedNotice.short || '');
      setDescription(passedNotice.description || passedNotice.full || '');
      setValidTill(passedNotice.validTill || '');
      setFetching(false);
      return;
    }

    const loadNotice = async () => {
      try {
        setFetching(true);
        const notice = await getNoticeById(schoolId, noticeId);
        if (notice) {
          setTitle(notice.title || '');
          setShortDescription(notice.shortDescription || '');
          setDescription(notice.description || '');
          setValidTill(notice.validTill || '');
        } else {
          Alert.alert('Error', 'Notice not found');
        }
      } catch (error) {
        Alert.alert('Error', extractApiErrorMessage(error, 'Failed to load notice details'));
        console.error(error);
      } finally {
        setFetching(false);
      }
    };

    loadNotice();
  }, [editMode, noticeId, passedNotice, schoolId]);

  const handleSave = async () => {
    if (!isAdmin) {
      Alert.alert('Access Denied', 'Only administrators can manage notices.');
      return;
    }
    if (!title.trim()) {
      Alert.alert('Validation Error', 'Please enter a notice title');
      return;
    }
    if (!description.trim()) {
      Alert.alert('Validation Error', 'Please enter the full notice details');
      return;
    }

    try {
      setLoading(true);
      const noticeData = {
        schoolId,
        title: title.trim(),
        shortDescription: shortDescription.trim() || null,
        description: description.trim(),
        validTill: validTill || null,
      };

      if (editMode && noticeId) {
        await updateNotice(schoolId, noticeId, noticeData);
        Alert.alert('Success', 'Notice updated successfully');
      } else {
        await createNotice(schoolId, noticeData);
        Alert.alert('Success', 'Notice created successfully');
      }

      navigation && navigation.pop();
    } catch (error) {
      Alert.alert(
        'Error',
        extractApiErrorMessage(
          error,
          editMode ? 'Failed to update notice' : 'Failed to create notice'
        )
      );
      console.error(error);
    } finally {
      setLoading(false);
    }
  };

  const handleCancel = () => {
    if (navigation) {
      navigation.pop();
    }
  };

  if (!isAdmin) {
    return (
      <View style={styles.container}>
        <SubHeader title={editMode ? 'Edit Notice' : 'Add Notice'} />
        <View style={styles.loader}>
          <Text style={styles.label}>Only administrators can add or edit notices.</Text>
          <TouchableOpacity
            style={[styles.cancelButton, { flex: 0, paddingHorizontal: 24, marginTop: 12 }]}
            onPress={handleCancel}
          >
            <Text style={styles.cancelButtonText}>Go Back</Text>
          </TouchableOpacity>
        </View>
      </View>
    );
  }

  if (fetching) {
    return (
      <View style={styles.container}>
        <SubHeader title={editMode ? 'Edit Notice' : 'Add Notice'} />
        <View style={styles.loader}>
          <ActivityIndicator size="large" color="#0A5ED7" />
        </View>
      </View>
    );
  }

  return (
    <KeyboardAvoidingView
      behavior={Platform.OS === 'ios' ? 'padding' : 'height'}
      style={styles.container}
    >
      <SubHeader title={editMode ? 'Edit Notice' : 'Add Notice'} />

      <ScrollView style={styles.scrollContainer} showsVerticalScrollIndicator={false}>
        <View style={styles.formCard}>
          {/* Title Input */}
          <View style={styles.formGroup}>
            <Text style={styles.label}>Notice Title *</Text>
            <TextInput
              style={styles.input}
              placeholder="Enter notice title"
              value={title}
              onChangeText={setTitle}
              placeholderTextColor="#999"
              maxLength={150}
              editable={!loading}
            />
            <Text style={styles.charCount}>{title.length}/150</Text>
          </View>

          {/* Short Description */}
          <View style={styles.formGroup}>
            <Text style={styles.label}>Short Description (Optional)</Text>
            <TextInput
              style={[styles.input, styles.multilineInput]}
              placeholder="Enter brief summary (auto-generated if left blank)"
              value={shortDescription}
              onChangeText={setShortDescription}
              placeholderTextColor="#999"
              multiline
              numberOfLines={3}
              maxLength={300}
              editable={!loading}
            />
            <Text style={styles.charCount}>{shortDescription.length}/300</Text>
          </View>

          {/* Full Description */}
          <View style={styles.formGroup}>
            <Text style={styles.label}>Full Description *</Text>
            <TextInput
              style={[styles.input, styles.multilineInput, { minHeight: 150 }]}
              placeholder="Enter complete notice details"
              value={description}
              onChangeText={setDescription}
              placeholderTextColor="#999"
              multiline
              numberOfLines={8}
              textAlignVertical="top"
              maxLength={2000}
              editable={!loading}
            />
            <Text style={styles.charCount}>{description.length}/2000</Text>
          </View>

          {/* Valid Till Date */}
          <View style={styles.formGroup}>
            <View
              style={{
                flexDirection: 'row',
                justifyContent: 'space-between',
                alignItems: 'center',
                marginBottom: 6,
              }}
            >
              <Text style={[styles.label, { marginBottom: 0 }]}>
                Valid Till (Optional)
              </Text>
              {Boolean(validTill) && !loading && (
                <TouchableOpacity onPress={() => setValidTill('')}>
                  <Text style={{ color: '#d32f2f', fontSize: 12, fontWeight: '600' }}>
                    Clear
                  </Text>
                </TouchableOpacity>
              )}
            </View>
            <DatePickerInput
              label="Valid Till"
              value={validTill}
              onChange={setValidTill}
              placeholder="Select expiry date (YYYY-MM-DD)"
              minimumDate={new Date()}
              maximumDate={null}
              disabled={loading}
            />
          </View>

          {/* Action Buttons */}
          <View style={styles.buttonContainer}>
            <TouchableOpacity
              style={styles.cancelButton}
              onPress={handleCancel}
              disabled={loading}
            >
              <Text style={styles.cancelButtonText}>Cancel</Text>
            </TouchableOpacity>

            <TouchableOpacity
              style={[styles.submitButton, loading && styles.disabledButton]}
              onPress={handleSave}
              disabled={loading}
            >
              <Text style={styles.submitButtonText}>
                {loading ? 'Saving...' : editMode ? 'Update' : 'Create'} Notice
              </Text>
            </TouchableOpacity>
          </View>
        </View>
      </ScrollView>
    </KeyboardAvoidingView>
  );
}
