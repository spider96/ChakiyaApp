import React, { useState, useCallback, useContext } from 'react';
import {
  View,
  Text,
  ScrollView,
  TouchableOpacity,
  Image,
  ActivityIndicator,
  RefreshControl,
  Modal,
  StyleSheet,
  Dimensions,
} from 'react-native';
import { useFocusEffect } from '@react-navigation/native';
import { ImageIcon, X } from 'lucide-react-native';
import SubHeader from '../components/SubHeader';
import { AuthContext } from '../auth/AuthContext';
import { getEffectiveSchoolId } from '../constants/config';
import { getSchoolGallery } from '../services/galleryService';

const { width } = Dimensions.get('window');
const CARD_WIDTH = (width - 42) / 2;

export default function GalleryScreen() {
  const { user } = useContext(AuthContext);
  const schoolId = getEffectiveSchoolId(user);

  const [images, setImages] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [errorMsg, setErrorMsg] = useState(null);
  const [selectedImage, setSelectedImage] = useState(null);

  const loadGallery = useCallback(async () => {
    try {
      setErrorMsg(null);
      const data = await getSchoolGallery(schoolId);
      setImages(Array.isArray(data) ? data : []);
    } catch (error) {
      setErrorMsg(
        error?.response?.data?.message || 'Unable to load school gallery.'
      );
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [schoolId]);

  useFocusEffect(
    useCallback(() => {
      loadGallery();
    }, [loadGallery])
  );

  return (
    <View style={styles.screen}>
      <SubHeader title="School Gallery" />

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
        {loading ? (
          <View style={styles.centerBox}>
            <ActivityIndicator size="large" color="#0B4DA2" />
            <Text style={styles.helperText}>Loading gallery...</Text>
          </View>
        ) : errorMsg ? (
          <View style={styles.centerBox}>
            <Text style={styles.errorText}>{errorMsg}</Text>
          </View>
        ) : images.length === 0 ? (
          <View style={styles.emptyCard}>
            <ImageIcon size={38} color="#94A3B8" />
            <Text style={styles.emptyTitle}>No Photos Available</Text>
            <Text style={styles.helperText}>
              School gallery photos will appear here once uploaded by an administrator.
            </Text>
          </View>
        ) : (
          <View style={styles.grid}>
            {images.map((item) => (
              <TouchableOpacity
                key={item.id}
                style={styles.card}
                activeOpacity={0.85}
                onPress={() => setSelectedImage(item)}
              >
                <Image source={{ uri: item.imageUrl }} style={styles.image} />
                {Boolean(item.title) && (
                  <View style={styles.captionBar}>
                    <Text style={styles.captionText} numberOfLines={1}>
                      {item.title}
                    </Text>
                  </View>
                )}
              </TouchableOpacity>
            ))}
          </View>
        )}
      </ScrollView>

      <Modal
        visible={Boolean(selectedImage)}
        transparent
        animationType="fade"
        onRequestClose={() => setSelectedImage(null)}
      >
        <View style={styles.previewBackdrop}>
          <TouchableOpacity
            style={styles.previewClose}
            onPress={() => setSelectedImage(null)}
          >
            <X size={24} color="#fff" />
          </TouchableOpacity>
          {selectedImage && (
            <>
              <Image
                source={{ uri: selectedImage.imageUrl }}
                style={styles.fullImage}
                resizeMode="contain"
              />
              {Boolean(selectedImage.title) && (
                <Text style={styles.previewCaption}>{selectedImage.title}</Text>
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
  centerBox: { alignItems: 'center', paddingVertical: 50 },
  helperText: { marginTop: 8, fontSize: 13, color: '#64748B', textAlign: 'center' },
  errorText: { fontSize: 14, color: '#DC2626', textAlign: 'center' },
  emptyCard: {
    backgroundColor: '#fff',
    borderRadius: 10,
    padding: 28,
    alignItems: 'center',
    elevation: 2,
  },
  emptyTitle: { marginTop: 10, fontSize: 16, fontWeight: '700', color: '#334155' },
  grid: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    justifyContent: 'space-between',
    gap: 12,
  },
  card: {
    width: CARD_WIDTH,
    backgroundColor: '#fff',
    borderRadius: 10,
    overflow: 'hidden',
    elevation: 2,
  },
  image: { width: '100%', height: 140, resizeMode: 'cover', backgroundColor: '#E2E8F0' },
  captionBar: { padding: 8 },
  captionText: { fontSize: 12, fontWeight: '600', color: '#1E293B' },
  previewBackdrop: {
    flex: 1,
    backgroundColor: 'rgba(0,0,0,0.92)',
    justifyContent: 'center',
    alignItems: 'center',
    padding: 16,
  },
  previewClose: { position: 'absolute', top: 44, right: 20, zIndex: 10, padding: 8 },
  fullImage: { width: '100%', height: '75%' },
  previewCaption: {
    color: '#fff',
    fontSize: 15,
    fontWeight: '600',
    marginTop: 14,
    textAlign: 'center',
  },
});
