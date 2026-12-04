import React, { useState, useEffect, useCallback, useContext } from 'react';
import { ScrollView, View, Text, TouchableOpacity, Image } from 'react-native';
import { useFocusEffect } from '@react-navigation/native';
import { Megaphone, Info, BookOpen, Users, ImageIcon, ChevronRight } from 'lucide-react-native';
import styles from '../style/HomeStyles';
import { useExitOnBack } from '../hooks/useBackHandler';
import { AuthContext } from '../auth/AuthContext';
import { getEffectiveSchoolId } from '../constants/config';
import { getActiveNotices } from '../api/noticeService';
import {
  getPublicFaculty,
  getInitials,
  formatFacultySubtitle,
} from '../services/facultyService';



// --- UI SUB-COMPONENTS ---
const NoticeItem = ({ text, onPress }) => (
  <TouchableOpacity style={styles.noticeItem} onPress={onPress} activeOpacity={0.7}>
    <View style={styles.bullet} />
    <Text style={[styles.noticeText, { flex: 1 }]} numberOfLines={2}>{text}</Text>
  </TouchableOpacity>
);

const GridItem = ({ icon, label, onPress }) => (
  <TouchableOpacity style={styles.gridBox} onPress={onPress} activeOpacity={0.75}>
    <View style={styles.iconWrapper}>{icon}</View>
    <Text style={styles.gridLabel}>{label}</Text>
  </TouchableOpacity>
);

const FacultyCard = ({ teacher, imageFailed, onImageError, onPress }) => {
  const showPhoto = Boolean(teacher?.photoUrl) && !imageFailed;
  return (
    <TouchableOpacity style={styles.fCard} onPress={onPress} activeOpacity={0.8}>
      {showPhoto ? (
        <Image
          source={{ uri: teacher.photoUrl }}
          style={styles.fImage}
          onError={() => onImageError(teacher.userId)}
        />
      ) : (
        <View style={styles.fImagePlaceholder}>
          <Text style={styles.fInitials}>{getInitials(teacher?.name)}</Text>
        </View>
      )}
      <View style={styles.fInfo}>
        <Text style={styles.fName} numberOfLines={1}>{teacher?.name || 'Faculty'}</Text>
        <Text style={styles.fRole} numberOfLines={2}>
          {formatFacultySubtitle(teacher)}
        </Text>
      </View>
    </TouchableOpacity>
  );
};

const ImageSlideshow = () => {
  const [currentImageIndex, setCurrentImageIndex] = useState(0);
  const [isLoading, setIsLoading] = useState(true);
  const [imageLoadError, setImageLoadError] = useState(false);
  
  // Array of banner images - add more images as needed
  const bannerImages = [
    require('../assets/banner.jpg'),
    require('../assets/banner.jpg'), // Replace with other image files
    require('../assets/banner.jpg'),
  ];

  useEffect(() => {
    const interval = setInterval(() => {
      setCurrentImageIndex((prevIndex) => (prevIndex + 1) % bannerImages.length);
    }, 4000); // Change image every 4 seconds

    return () => clearInterval(interval);
  }, [bannerImages.length]);

  const goToImage = (index) => {
    setCurrentImageIndex(index);
  };

  const handleImageLoad = () => {
    setIsLoading(false);
    setImageLoadError(false);
  };

  const handleImageError = () => {
    setIsLoading(false);
    setImageLoadError(true);
  };

  return (
    <View style={styles.slideshowContainer}>
      {isLoading && !imageLoadError && (
        <View style={styles.heroImage}>
          <Text style={styles.loadingText}>Loading Image...</Text>
        </View>
      )}
      {imageLoadError && (
        <View style={styles.heroImage}>
          <Text style={styles.errorText}>Image Not Available</Text>
        </View>
      )}
      {!imageLoadError && (
        <Image 
          source={bannerImages[currentImageIndex]} 
          style={styles.heroImage}
          onLoad={handleImageLoad}
          onError={handleImageError}
        />
      )}
      {/* Dots Indicator */}
      <View style={styles.dotsContainer}>
        {bannerImages.map((_, index) => (
          <TouchableOpacity
            key={index}
            style={[
              styles.dot,
              index === currentImageIndex ? styles.activeDot : styles.inactiveDot,
            ]}
            onPress={() => goToImage(index)}
          />
        ))}
      </View>
    </View>
  );
};

const HomeContent = ({ navigation }) => {
  // This hook correctly handles the back press on the home screen,
  // showing an exit confirmation dialog. It is only active on this screen.
  useExitOnBack();

  const { user } = useContext(AuthContext);
  const schoolId = getEffectiveSchoolId(user);
  const [recentNotices, setRecentNotices] = useState([]);
  const [noticesLoading, setNoticesLoading] = useState(true);
  const [faculty, setFaculty] = useState([]);
  const [facultyLoading, setFacultyLoading] = useState(true);
  const [failedFacultyImages, setFailedFacultyImages] = useState({});

  useFocusEffect(
    useCallback(() => {
      let isMounted = true;

      const fetchHomeData = async () => {
        const [noticesResult, facultyResult] = await Promise.allSettled([
          getActiveNotices(schoolId),
          getPublicFaculty(schoolId),
        ]);

        if (!isMounted) return;

        if (noticesResult.status === 'fulfilled') {
          const data = noticesResult.value;
          setRecentNotices(Array.isArray(data) ? data.slice(0, 3) : []);
        } else {
          console.log('Failed to load home notices:', noticesResult.reason?.message);
        }
        setNoticesLoading(false);

        if (facultyResult.status === 'fulfilled') {
          const list = facultyResult.value;
          setFaculty(Array.isArray(list) ? list : []);
        } else {
          console.log('Failed to load home faculty:', facultyResult.reason?.message);
        }
        setFacultyLoading(false);
      };

      fetchHomeData();
      return () => {
        isMounted = false;
      };
    }, [schoolId])
  );

  const openNoticeBoard = () => {
    navigation && navigation.navigate('NOTICES');
  };

  const openFacultyDirectory = (selectedTeacherId = null) => {
    if (!navigation) return;
    navigation.navigate(
      'FACULTY',
      selectedTeacherId ? { selectedTeacherId } : undefined
    );
  };

  const handleFacultyImageError = (userId) => {
    setFailedFacultyImages((prev) => ({ ...prev, [userId]: true }));
  };

  return (
      <ScrollView showsVerticalScrollIndicator={false} style={styles.scrollContainer}>
        
        {/* 1. Hero Banner Slideshow */}
        <View style={styles.heroContainer}>
          <ImageSlideshow />
        </View>

        {/* 2. Notice Board */}
        <View style={styles.card}>
          <View style={styles.noticeHeader}>
            <View style={{flexDirection: 'row', alignItems: 'center'}}>
              <Megaphone color="white" size={18} />
              <Text style={styles.noticeTitle}>Notice Board</Text>
            </View>
            <TouchableOpacity style={styles.viewAllBtnHeader} onPress={openNoticeBoard}>
              <Text style={styles.viewAllTextHeader}>View All</Text>
              <ChevronRight color="#0056b3" size={14} />
            </TouchableOpacity>
          </View>
          <View style={styles.noticeList}>
            {noticesLoading ? (
              <Text style={styles.noticeText}>Loading notices...</Text>
            ) : recentNotices.length > 0 ? (
              recentNotices.map((notice) => (
                <NoticeItem
                  key={notice.id}
                  text={notice.title}
                  onPress={openNoticeBoard}
                />
              ))
            ) : (
              <Text style={styles.noticeText}>No active notices at the moment.</Text>
            )}
            <TouchableOpacity style={styles.viewAllInline} onPress={openNoticeBoard}>
              <Text style={styles.viewAllInlineText}>View All</Text>
              <ChevronRight color="#0056b3" size={14} />
            </TouchableOpacity>
          </View>
        </View>

        {/* 3. Quick Links Grid */}
        <View style={styles.gridContainer}>
          <GridItem icon={<Info color="#0056b3" size={30} />} label="About Us" />
          <GridItem icon={<BookOpen color="#0056b3" size={30} />} label="Courses" />
          <GridItem
            icon={<Users color="#0056b3" size={30} />}
            label="Faculty"
            onPress={() => openFacultyDirectory()}
          />
          <GridItem icon={<ImageIcon color="#0056b3" size={30} />} label="Gallery" />
        </View>

        {/* 4. About Us Section */}
        <View style={styles.sectionCard}>
          <Text style={styles.sectionTitleMain}>About Us</Text>
          <View style={styles.titleUnderline} />
          <Text style={styles.sectionPara}>
            UCHCH MADHYAMIK VIDYALAYA CHAKIYA is a reputed government institution committed to excellence.
          </Text>
          <TouchableOpacity style={styles.readMore}>
            <Text style={styles.readMoreText}>Read More</Text>
            <ChevronRight color="#0056b3" size={14} />
          </TouchableOpacity>
        </View>

        {/* 4.1 Courses Offered Section */}
        <View style={styles.sectionCard}>
          <Text style={styles.sectionTitleMain}>Courses Offered</Text>
          <View style={styles.titleUnderline} />
          <View style={styles.coursesList}>
            <View style={styles.courseItem}>
              <Text style={styles.courseBullet}>•</Text>
              <Text style={styles.courseText}>Class 09-10 (Matric Board)</Text>
            </View>
            <View style={styles.courseItem}>
              <Text style={styles.courseBullet}>•</Text>
              <Text style={styles.courseText}>Class 11-12 (Science & Arts)</Text>
            </View>
          </View>
        </View>

        {/* 5. Our Faculty Section */}
        <View style={styles.facultyHeader}>
          <Text style={styles.sectionTitleMain}>Our Faculty</Text>
          <TouchableOpacity
            style={styles.facultyViewAll}
            onPress={() => openFacultyDirectory()}
          >
            <Text style={styles.viewAllInlineText}>View All</Text>
            <ChevronRight color="#0056b3" size={14} />
          </TouchableOpacity>
        </View>

        {facultyLoading ? (
          <View style={styles.facultyEmptyCard}>
            <Text style={styles.facultyEmptyText}>Loading faculty...</Text>
          </View>
        ) : faculty.length > 0 ? (
          <ScrollView horizontal showsHorizontalScrollIndicator={false} style={styles.facultyScroll}>
            {faculty.map((teacher) => (
              <FacultyCard
                key={String(teacher.userId)}
                teacher={teacher}
                imageFailed={Boolean(failedFacultyImages[teacher.userId])}
                onImageError={handleFacultyImageError}
                onPress={() => openFacultyDirectory(teacher.userId)}
              />
            ))}
          </ScrollView>
        ) : (
          <View style={styles.facultyEmptyCard}>
            <Text style={styles.facultyEmptyText}>No faculty members available at the moment.</Text>
          </View>
        )}

      {/* <View style={{height: 40}} /> */}
      </ScrollView>
  );
};


export default HomeContent;