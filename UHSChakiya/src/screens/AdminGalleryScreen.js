import React, { useState, useCallback, useContext, useMemo } from 'react';
import {
  View,
  Text,
  ScrollView,
  TouchableOpacity,
  Image,
  ActivityIndicator,
  RefreshControl,
  Modal,
  TextInput,
  Alert,
  StyleSheet,
  Dimensions,
} from 'react-native';
import { useFocusEffect } from '@react-navigation/native';
import {
  Plus,
  Trash2,
  CheckCircle2,
  Circle,
  X,
  ArrowLeft,
  ArrowRight,
  ImageIcon,
  Save,
} from 'lucide-react-native';
import SubHeader from '../components/SubHeader';
import { AuthContext } from '../auth/AuthContext';
import { getEffectiveSchoolId } from '../constants/config';
import {
  getSchoolGallery,
  uploadGalleryImage,
  updateSchoolBanners,
  deleteGalleryImage,
} from '../services/galleryService';
import { pickGalleryPhoto } from '../utils/utils';

const MAX_BANNERS = 3;
const { width } = Dimensions.get('window');
const GRID_CARD_WIDTH = (width - 44) / 2;

export default function AdminGalleryScreen() {
  const { user } = useContext(AuthContext);
  const schoolId = getEffectiveSchoolId(user);

  const [gallery, setGallery] = useState([]);
  const [selectedBannerIds, setSelectedBannerIds] = useState([]);
  const [savedBannerIds, setSavedBannerIds] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [savingBanners, setSavingBanners] = useState(false);
  const [uploading, setUploading] = useState(false);
  const [errorMsg, setErrorMsg] = useState(null);

  const [pendingAsset, setPendingAsset] = useState(null);
  const [captionInput, setCaptionInput] = useState('');
  const [previewImage, setPreviewImage] = useState(null);

  const syncFromGallery = useCallback((items) => {
    const list = Array.isArray(items) ? items : [];
    setGallery(list);
    const activeBanners = list
      .filter((item) => item.banner)
      .sort((a, b) => (a.bannerOrder ?? 99) - (b.bannerOrder ?? 99))
      .slice(0, MAX_BANNERS)
      .map((item) => item.id);
    setSelectedBannerIds(activeBanners);
    setSavedBannerIds(activeBanners);
  }, []);

  const loadGallery = useCallback(async () => {
    try {
      setErrorMsg(null);
      const data = await getSchoolGallery(schoolId);
      syncFromGallery(data);
    } catch (error) {
      setErrorMsg(
        error?.response?.data?.message || 'Unable to load school gallery.'
      );
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [schoolId, syncFromGallery]);

  useFocusEffect(
    useCallback(() => {
      loadGallery();
    }, [loadGallery])
  );

  const galleryById = useMemo(() => {
    const map = {};
    gallery.forEach((item) => {
      map[item.id] = item;
    });
    return map;
  }, [gallery]);

  const selectedBanners = useMemo(
    () => selectedBannerIds.map((id) => galleryById[id]).filter(Boolean),
    [selectedBannerIds, galleryById]
  );

  const hasUnsavedBannerChanges = useMemo(() => {
    if (selectedBannerIds.length !== savedBannerIds.length) return true;
    return selectedBannerIds.some((id, idx) => id !== savedBannerIds[idx]);
  }, [selectedBannerIds, savedBannerIds]);

  const handleOpenPicker = () => {
    Alert.alert(
      'Upload Gallery Photo',
      'Choose an image source',
      [
        { text: 'Camera', onPress: () => startPick(true) },
        { text: 'Device Gallery', onPress: () => startPick(false) },
        { text: 'Cancel', style: 'cancel' },
      ],
      { cancelable: true }
    );
  };

  const startPick = async (useCamera) => {
    try {
      const picked = await pickGalleryPhoto(useCamera);
      if (!picked) return;
      setPendingAsset(picked);
      setCaptionInput('');
    } catch (error) {
      Alert.alert('Picker Error', error?.message || 'Unable to select image.');
    }
  };

  const handleConfirmUpload = async () => {
    if (!pendingAsset || uploading) return;
    setUploading(true);
    try {
      await uploadGalleryImage(schoolId, pendingAsset, captionInput);
      setPendingAsset(null);
      setCaptionInput('');
      await loadGallery();
      Alert.alert('Success', 'Image uploaded to school gallery.');
    } catch (error) {
      Alert.alert(
        'Upload Failed',
        error?.response?.data?.message || error?.message || 'Unable to upload image.'
      );
    } finally {
      setUploading(false);
    }
  };

  const toggleBannerSelection = (imageId) => {
    setSelectedBannerIds((prev) => {
      if (prev.includes(imageId)) {
        return prev.filter((id) => id !== imageId);
      }
      if (prev.length >= MAX_BANNERS) {
        Alert.alert(
          'Banner Limit Reached',
          `You can select up to ${MAX_BANNERS} banner images. Deselect one first.`
        );
        return prev;
      }
      return [...prev, imageId];
    });
  };

  const moveBanner = (index, direction) => {
    const targetIndex = index + direction;
    if (targetIndex < 0 || targetIndex >= selectedBannerIds.length) return;
    setSelectedBannerIds((prev) => {
      const copy = [...prev];
      const temp = copy[index];
      copy[index] = copy[targetIndex];
      copy[targetIndex] = temp;
      return copy;
    });
  };

  const handleSaveBanners = async () => {
    if (savingBanners) return;
    setSavingBanners(true);
    try {
      await updateSchoolBanners(schoolId, selectedBannerIds);
      await loadGallery();
      Alert.alert('Saved', 'Home banner images updated successfully.');
    } catch (error) {
      Alert.alert(
        'Error',
        error?.response?.data?.message || 'Unable to update banner images.'
      );
    } finally {
      setSavingBanners(false);
    }
  };

  const handleDeleteImage = (item) => {
    Alert.alert(
      'Delete Image',
      item.banner
        ? 'This image is currently used as a Home banner. Deleting it will also remove it from banners. Continue?'
        : 'Remove this image from the school gallery?',
      [
        { text: 'Cancel', style: 'cancel' },
        {
          text: 'Delete',
          style: 'destructive',
          onPress: async () => {
            try {
              await deleteGalleryImage(schoolId, item.id);
              await loadGallery();
            } catch (error) {
              Alert.alert(
                'Delete Failed',
                error?.response?.data?.message || 'Unable to delete image.'
              );
            }
          },
        },
      ]
    );
  };

  return (
    <View style={styles.screen}>
      <SubHeader title="Gallery & Banners" />

      <ScrollView
        style={styles.scroll}
        contentContainerStyle={styles.scrollContent}
        refreshControl={
          <RefreshControl
            refreshing={refreshing}
            onRefresh={() => {
              setRefreshing(true);
              loadGallery();
            }}
          />
        }
      >
        {/* Active Banner Selection Section */}
        <View style={styles.sectionCard}>
          <View style={styles.sectionHeaderRow}>
            <View>
              <Text style={styles.sectionTitle}>Home Banner Slideshow</Text>
              <Text style={styles.sectionSubtitle}>
                Select up to {MAX_BANNERS} images from the gallery ({selectedBannerIds.length}/{MAX_BANNERS})
              </Text>
            </View>
            {hasUnsavedBannerChanges && (
              <TouchableOpacity
                style={[styles.saveBtn, savingBanners && styles.disabledBtn]}
                onPress={handleSaveBanners}
                disabled={savingBanners}
              >
                {savingBanners ? (
                  <ActivityIndicator size="small" color="#fff" />
                ) : (
                  <>
                    <Save size={15} color="#fff" />
                    <Text style={styles.saveBtnText}>Save</Text>
                  </>
                )}
              </TouchableOpacity>
            )}
          </View>

          {selectedBanners.length === 0 ? (
            <View style={styles.emptyBannerBox}>
              <Text style={styles.emptyBannerText}>
                No custom banner selected. Home screen will show the default school banner.
              </Text>
            </View>
          ) : (
            <ScrollView
              horizontal
              showsHorizontalScrollIndicator={false}
              contentContainerStyle={styles.bannerStrip}
            >
              {selectedBanners.map((item, idx) => (
                <View key={item.id} style={styles.bannerThumbCard}>
                  <Image source={{ uri: item.imageUrl }} style={styles.bannerThumbImg} />
                  <View style={styles.bannerOrderBadge}>
                    <Text style={styles.bannerOrderText}>#{idx + 1}</Text>
                  </View>
                  <TouchableOpacity
                    style={styles.bannerRemoveBtn}
                    onPress={() => toggleBannerSelection(item.id)}
                  >
                    <X size={14} color="#fff" />
                  </TouchableOpacity>
                  <View style={styles.reorderRow}>
                    <TouchableOpacity
                      style={[styles.reorderBtn, idx === 0 && styles.reorderDisabled]}
                      disabled={idx === 0}
                      onPress={() => moveBanner(idx, -1)}
                    >
                      <ArrowLeft size={14} color="#0B4DA2" />
                    </TouchableOpacity>
                    <TouchableOpacity
                      style={[
                        styles.reorderBtn,
                        idx === selectedBanners.length - 1 && styles.reorderDisabled,
                      ]}
                      disabled={idx === selectedBanners.length - 1}
                      onPress={() => moveBanner(idx, 1)}
                    >
                      <ArrowRight size={14} color="#0B4DA2" />
                    </TouchableOpacity>
                  </View>
                </View>
              ))}
            </ScrollView>
          )}
        </View>

        {/* Upload Header */}
        <View style={styles.galleryHeaderRow}>
          <Text style={styles.galleryHeading}>School Gallery ({gallery.length})</Text>
          <TouchableOpacity style={styles.uploadBtn} onPress={handleOpenPicker}>
            <Plus size={16} color="#fff" />
            <Text style={styles.uploadBtnText}>Upload Photo</Text>
          </TouchableOpacity>
        </View>

        {loading ? (
          <View style={styles.centerBox}>
            <ActivityIndicator size="large" color="#0B4DA2" />
            <Text style={styles.helperText}>Loading gallery...</Text>
          </View>
        ) : errorMsg ? (
          <View style={styles.centerBox}>
            <Text style={styles.errorText}>{errorMsg}</Text>
          </View>
        ) : gallery.length === 0 ? (
          <View style={styles.emptyGalleryBox}>
            <ImageIcon size={36} color="#94A3B8" />
            <Text style={styles.emptyGalleryTitle}>No Gallery Photos Yet</Text>
            <Text style={styles.helperText}>
              Tap "Upload Photo" to add school photos and choose up to 3 banners.
            </Text>
          </View>
        ) : (
          <View style={styles.grid}>
            {gallery.map((item) => {
              const bannerIdx = selectedBannerIds.indexOf(item.id);
              const isSelected = bannerIdx !== -1;

              return (
                <View
                  key={item.id}
                  style={[styles.gridCard, isSelected && styles.gridCardSelected]}
                >
                  <TouchableOpacity
                    activeOpacity={0.85}
                    onPress={() => setPreviewImage(item)}
                  >
                    <Image source={{ uri: item.imageUrl }} style={styles.gridImg} />
                  </TouchableOpacity>

                  {isSelected && (
                    <View style={styles.selectedBadge}>
                      <Text style={styles.selectedBadgeText}>Banner #{bannerIdx + 1}</Text>
                    </View>
                  )}

                  <View style={styles.cardBody}>
                    <Text style={styles.cardTitle} numberOfLines={1}>
                      {item.title || 'School Photo'}
                    </Text>

                    <View style={styles.cardActions}>
                      <TouchableOpacity
                        style={[
                          styles.bannerToggleBtn,
                          isSelected && styles.bannerToggleActive,
                        ]}
                        onPress={() => toggleBannerSelection(item.id)}
                      >
                        {isSelected ? (
                          <CheckCircle2 size={14} color="#fff" />
                        ) : (
                          <Circle size={14} color="#0B4DA2" />
                        )}
                        <Text
                          style={[
                            styles.bannerToggleText,
                            isSelected && styles.bannerToggleTextActive,
                          ]}
                        >
                          {isSelected ? 'Banner' : 'Set Banner'}
                        </Text>
                      </TouchableOpacity>

                      <TouchableOpacity
                        style={styles.deleteBtn}
                        onPress={() => handleDeleteImage(item)}
                      >
                        <Trash2 size={15} color="#DC2626" />
                      </TouchableOpacity>
                    </View>
                  </View>
                </View>
              );
            })}
          </View>
        )}
      </ScrollView>

      {/* Upload Caption Modal */}
      <Modal
        visible={Boolean(pendingAsset)}
        transparent
        animationType="fade"
        onRequestClose={() => !uploading && setPendingAsset(null)}
      >
        <View style={styles.modalBackdrop}>
          <View style={styles.modalCard}>
            <Text style={styles.modalTitle}>Upload to Gallery</Text>
            {pendingAsset?.uri && (
              <Image source={{ uri: pendingAsset.uri }} style={styles.modalPreviewImg} />
            )}
            <TextInput
              style={styles.captionInput}
              placeholder="Optional caption / title (e.g., Annual Sports Day)"
              placeholderTextColor="#94A3B8"
              maxLength={150}
              value={captionInput}
              onChangeText={setCaptionInput}
            />
            <View style={styles.modalActions}>
              <TouchableOpacity
                style={styles.modalCancelBtn}
                disabled={uploading}
                onPress={() => setPendingAsset(null)}
              >
                <Text style={styles.modalCancelText}>Cancel</Text>
              </TouchableOpacity>
              <TouchableOpacity
                style={[styles.modalUploadBtn, uploading && styles.disabledBtn]}
                disabled={uploading}
                onPress={handleConfirmUpload}
              >
                {uploading ? (
                  <ActivityIndicator size="small" color="#fff" />
                ) : (
                  <Text style={styles.modalUploadText}>Upload</Text>
                )}
              </TouchableOpacity>
            </View>
          </View>
        </View>
      </Modal>

      {/* Fullscreen Image Preview Modal */}
      <Modal
        visible={Boolean(previewImage)}
        transparent
        animationType="fade"
        onRequestClose={() => setPreviewImage(null)}
      >
        <View style={styles.previewBackdrop}>
          <TouchableOpacity
            style={styles.previewClose}
            onPress={() => setPreviewImage(null)}
          >
            <X size={24} color="#fff" />
          </TouchableOpacity>
          {previewImage && (
            <>
              <Image
                source={{ uri: previewImage.imageUrl }}
                style={styles.fullImage}
                resizeMode="contain"
              />
              {Boolean(previewImage.title) && (
                <Text style={styles.previewCaption}>{previewImage.title}</Text>
              )}
            </>
          )}
        </View>
      </Modal>
    </View>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: '#F8FAFC' },
  scroll: { flex: 1 },
  scrollContent: { padding: 14, paddingBottom: 32 },
  sectionCard: {
    backgroundColor: '#FFFFFF',
    borderRadius: 10,
    padding: 14,
    marginBottom: 16,
    elevation: 2,
  },
  sectionHeaderRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 10,
  },
  sectionTitle: { fontSize: 16, fontWeight: '700', color: '#0F172A' },
  sectionSubtitle: { fontSize: 12, color: '#64748B', marginTop: 2 },
  saveBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
    backgroundColor: '#16A34A',
    paddingHorizontal: 12,
    paddingVertical: 8,
    borderRadius: 6,
  },
  saveBtnText: { color: '#fff', fontWeight: '700', fontSize: 13 },
  disabledBtn: { opacity: 0.6 },
  emptyBannerBox: {
    backgroundColor: '#F1F5F9',
    padding: 12,
    borderRadius: 8,
  },
  emptyBannerText: { fontSize: 13, color: '#475569' },
  bannerStrip: { gap: 10 },
  bannerThumbCard: {
    width: 145,
    backgroundColor: '#F8FAFC',
    borderRadius: 8,
    overflow: 'hidden',
    borderWidth: 1,
    borderColor: '#CBD5E1',
  },
  bannerThumbImg: { width: '100%', height: 86, resizeMode: 'cover' },
  bannerOrderBadge: {
    position: 'absolute',
    top: 6,
    left: 6,
    backgroundColor: '#0B4DA2',
    paddingHorizontal: 7,
    paddingVertical: 2,
    borderRadius: 4,
  },
  bannerOrderText: { color: '#fff', fontSize: 11, fontWeight: '700' },
  bannerRemoveBtn: {
    position: 'absolute',
    top: 6,
    right: 6,
    backgroundColor: 'rgba(15, 23, 42, 0.75)',
    borderRadius: 12,
    padding: 4,
  },
  reorderRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    paddingHorizontal: 8,
    paddingVertical: 6,
    backgroundColor: '#fff',
  },
  reorderBtn: {
    padding: 4,
    borderRadius: 4,
    backgroundColor: '#EFF6FF',
  },
  reorderDisabled: { opacity: 0.35 },
  galleryHeaderRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 12,
  },
  galleryHeading: { fontSize: 16, fontWeight: '700', color: '#0F172A' },
  uploadBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    backgroundColor: '#0B4DA2',
    paddingHorizontal: 14,
    paddingVertical: 9,
    borderRadius: 8,
  },
  uploadBtnText: { color: '#fff', fontWeight: '700', fontSize: 13 },
  centerBox: { alignItems: 'center', paddingVertical: 40 },
  helperText: { marginTop: 8, fontSize: 13, color: '#64748B', textAlign: 'center' },
  errorText: { fontSize: 14, color: '#DC2626', textAlign: 'center' },
  emptyGalleryBox: {
    backgroundColor: '#fff',
    borderRadius: 10,
    padding: 28,
    alignItems: 'center',
    elevation: 1,
  },
  emptyGalleryTitle: { marginTop: 10, fontSize: 16, fontWeight: '700', color: '#334155' },
  grid: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    justifyContent: 'space-between',
    gap: 12,
  },
  gridCard: {
    width: GRID_CARD_WIDTH,
    backgroundColor: '#FFFFFF',
    borderRadius: 10,
    overflow: 'hidden',
    elevation: 2,
    borderWidth: 1,
    borderColor: '#E2E8F0',
  },
  gridCardSelected: {
    borderColor: '#0B4DA2',
    borderWidth: 2,
  },
  gridImg: { width: '100%', height: 120, resizeMode: 'cover', backgroundColor: '#E2E8F0' },
  selectedBadge: {
    position: 'absolute',
    top: 8,
    left: 8,
    backgroundColor: '#0B4DA2',
    paddingHorizontal: 8,
    paddingVertical: 3,
    borderRadius: 5,
  },
  selectedBadgeText: { color: '#fff', fontSize: 11, fontWeight: '700' },
  cardBody: { padding: 10 },
  cardTitle: { fontSize: 13, fontWeight: '600', color: '#1E293B', marginBottom: 8 },
  cardActions: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' },
  bannerToggleBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
    paddingHorizontal: 8,
    paddingVertical: 5,
    borderRadius: 6,
    borderWidth: 1,
    borderColor: '#0B4DA2',
    backgroundColor: '#EFF6FF',
  },
  bannerToggleActive: {
    backgroundColor: '#0B4DA2',
    borderColor: '#0B4DA2',
  },
  bannerToggleText: { fontSize: 11, fontWeight: '700', color: '#0B4DA2' },
  bannerToggleTextActive: { color: '#fff' },
  deleteBtn: { padding: 6, borderRadius: 6, backgroundColor: '#FEF2F2' },
  modalBackdrop: {
    flex: 1,
    backgroundColor: 'rgba(15, 23, 42, 0.55)',
    justifyContent: 'center',
    padding: 20,
  },
  modalCard: {
    backgroundColor: '#fff',
    borderRadius: 12,
    padding: 16,
  },
  modalTitle: { fontSize: 17, fontWeight: '700', color: '#0F172A', marginBottom: 12 },
  modalPreviewImg: {
    width: '100%',
    height: 170,
    borderRadius: 8,
    resizeMode: 'cover',
    marginBottom: 12,
    backgroundColor: '#E2E8F0',
  },
  captionInput: {
    borderWidth: 1,
    borderColor: '#CBD5E1',
    borderRadius: 8,
    paddingHorizontal: 12,
    paddingVertical: 10,
    fontSize: 14,
    color: '#0F172A',
    marginBottom: 14,
  },
  modalActions: { flexDirection: 'row', justifyContent: 'flex-end', gap: 10 },
  modalCancelBtn: {
    paddingHorizontal: 14,
    paddingVertical: 10,
    borderRadius: 8,
    backgroundColor: '#F1F5F9',
  },
  modalCancelText: { color: '#475569', fontWeight: '600' },
  modalUploadBtn: {
    paddingHorizontal: 18,
    paddingVertical: 10,
    borderRadius: 8,
    backgroundColor: '#0B4DA2',
    minWidth: 88,
    alignItems: 'center',
  },
  modalUploadText: { color: '#fff', fontWeight: '700' },
  previewBackdrop: {
    flex: 1,
    backgroundColor: 'rgba(0,0,0,0.92)',
    justifyContent: 'center',
    alignItems: 'center',
    padding: 16,
  },
  previewClose: {
    position: 'absolute',
    top: 44,
    right: 20,
    zIndex: 10,
    padding: 8,
  },
  fullImage: { width: '100%', height: '75%' },
  previewCaption: {
    color: '#fff',
    fontSize: 15,
    fontWeight: '600',
    marginTop: 14,
    textAlign: 'center',
  },
});
