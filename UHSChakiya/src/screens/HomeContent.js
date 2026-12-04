import React, { useState, useEffect, useCallback, useContext, useRef } from 'react';
import { ScrollView, View, Text, TouchableOpacity, Image } from 'react-native';
import { useFocusEffect } from '@react-navigation/native';
import { Megaphone, Info, BookOpen, Users, ImageIcon, ChevronRight, Award } from 'lucide-react-native';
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
import { getSchoolBanners } from '../services/galleryService';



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

const DEFAULT_BANNER_IMAGE = require('../assets/banner.jpg');

const ImageSlideshow = ({ banners = [] }) => {
  const [currentImageIndex, setCurrentImageIndex] = useState(0);
  const [isLoading, setIsLoading] = useState(true);
  const [imageLoadError, setImageLoadError] = useState(false);

  const bannerImages =
    Array.isArray(banners) && banners.length > 0
      ? banners.slice(0, 3).map((item) => ({ uri: item.imageUrl }))
      : [DEFAULT_BANNER_IMAGE];

  useEffect(() => {
    setCurrentImageIndex(0);
    setImageLoadError(false);
    setIsLoading(true);
  }, [bannerImages.length]);

  useEffect(() => {
    if (bannerImages.length <= 1) return undefined;
    const interval = setInterval(() => {
      setCurrentImageIndex((prevIndex) => (prevIndex + 1) % bannerImages.length);
    }, 4000); // Change image every 4 seconds

    return () => clearInterval(interval);
  }, [bannerImages.length]);

  const safeIndex = currentImageIndex % bannerImages.length;

  const goToImage = (index) => {
    setImageLoadError(false);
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
          source={bannerImages[safeIndex]}
          style={styles.heroImage}
          onLoad={handleImageLoad}
          onError={handleImageError}
        />
      )}
      {/* Dots Indicator */}
      {bannerImages.length > 1 && (
        <View style={styles.dotsContainer}>
          {bannerImages.map((_, index) => (
            <TouchableOpacity
              key={index}
              style={[
                styles.dot,
                index === safeIndex ? styles.activeDot : styles.inactiveDot,
              ]}
              onPress={() => goToImage(index)}
            />
          ))}
        </View>
      )}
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
  const [banners, setBanners] = useState([]);
  const [aboutExpanded, setAboutExpanded] = useState(false);
  const scrollViewRef = useRef(null);
  const aboutYRef = useRef(0);
  const coursesYRef = useRef(0);

  useFocusEffect(
    useCallback(() => {
      let isMounted = true;

      const fetchHomeData = async () => {
        const [noticesResult, facultyResult, bannersResult] = await Promise.allSettled([
          getActiveNotices(schoolId),
          getPublicFaculty(schoolId),
          getSchoolBanners(schoolId),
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

        if (bannersResult.status === 'fulfilled') {
          const bannerList = bannersResult.value;
          setBanners(Array.isArray(bannerList) ? bannerList : []);
        } else {
          console.log('Failed to load home banners:', bannersResult.reason?.message);
        }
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

  const openGallery = () => {
    navigation && navigation.navigate('GALLERY');
  };

  const openResultsPortal = () => {
    navigation && navigation.navigate('RESULTS_PORTAL');
  };

  const scrollToSection = (yRef) => {
    if (scrollViewRef.current && typeof yRef.current === 'number') {
      scrollViewRef.current.scrollTo({ y: yRef.current, animated: true });
    }
  };

  const handleFacultyImageError = (userId) => {
    setFailedFacultyImages((prev) => ({ ...prev, [userId]: true }));
  };

  return (
      <ScrollView
        ref={scrollViewRef}
        showsVerticalScrollIndicator={false}
        style={styles.scrollContainer}
      >
        
        {/* 1. Hero Banner Slideshow */}
        <View style={styles.heroContainer}>
          <ImageSlideshow banners={banners} />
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
          <GridItem
            icon={<Info color="#0056b3" size={30} />}
            label="About Us"
            onPress={() => scrollToSection(aboutYRef)}
          />
          <GridItem
            icon={<BookOpen color="#0056b3" size={30} />}
            label="Courses"
            onPress={() => scrollToSection(coursesYRef)}
          />
          <GridItem
            icon={<Users color="#0056b3" size={30} />}
            label="Faculty"
            onPress={() => openFacultyDirectory()}
          />
          <GridItem
            icon={<ImageIcon color="#0056b3" size={30} />}
            label="Gallery"
            onPress={openGallery}
          />
        </View>

        {/* 3.1 Results Portal Banner */}
        <TouchableOpacity
          style={styles.resultsPortalBanner}
          onPress={openResultsPortal}
          activeOpacity={0.85}
        >
          <View style={styles.resultsPortalLeft}>
            <Award color="#FDE68A" size={28} />
            <View style={styles.resultsPortalTextWrap}>
              <Text style={styles.resultsPortalTitle}>Exam Results Portal</Text>
              <Text style={styles.resultsPortalSub}>
                Check published marksheet with Admission No & DOB
              </Text>
            </View>
          </View>
          <ChevronRight color="#fff" size={20} />
        </TouchableOpacity>

        {/* 4. About Us Section */}
        <View
          style={styles.sectionCard}
          onLayout={(e) => {
            aboutYRef.current = e.nativeEvent.layout.y;
          }}
        >
          <Text style={styles.sectionTitleMain}>About Us</Text>
          <View style={styles.titleUnderline} />
          <Text style={styles.sectionPara}>
            UCHCH MADHYAMIK VIDYALAYA CHAKIYA is a reputed government institution committed to excellence.
            {aboutExpanded
              ? ' Affiliated to BSEB, the school offers Class 09-10 (Matric) and Class 11-12 (Science & Arts) education with dedicated BPSC-appointed faculty, regular assessments, and transparent portal results.'
              : ''}
          </Text>
          <TouchableOpacity
            style={styles.readMore}
            onPress={() => setAboutExpanded((prev) => !prev)}
          >
            <Text style={styles.readMoreText}>
              {aboutExpanded ? 'Read Less' : 'Read More'}
            </Text>
            <ChevronRight color="#0056b3" size={14} />
          </TouchableOpacity>
        </View>

        {/* 4.1 Courses Offered Section */}
        <View
          style={styles.sectionCard}
          onLayout={(e) => {
            coursesYRef.current = e.nativeEvent.layout.y;
          }}
        >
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