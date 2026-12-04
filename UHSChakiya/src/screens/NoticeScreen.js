import React, { useState, useCallback, useContext, memo } from 'react';
import { useFocusEffect } from '@react-navigation/native';
import styles from '../style/NoticeStyles';
import SubHeader from '../components/SubHeader';
import {
    View,
    Text,
    FlatList,
    TouchableOpacity,
    ActivityIndicator,
    RefreshControl,
    Alert,
} from 'react-native';
import Icon from 'react-native-vector-icons/MaterialIcons';
import AsyncStorage from '@react-native-async-storage/async-storage';

import { AuthContext } from '../auth/AuthContext';
import { getEffectiveSchoolId } from '../constants/config';
import { getActiveNotices, getAllNotices, deleteNotice } from '../api/noticeService';

const getStorageKey = (schoolId, showActions) =>
    `CACHED_NOTICES_${schoolId}_${showActions ? 'all' : 'active'}`;

const parseNoticeDate = (dateValue) => {
    if (!dateValue) return null;
    if (/^\d{4}-\d{2}-\d{2}$/.test(dateValue)) {
        const [year, month, day] = dateValue.split('-').map(Number);
        return new Date(year, month - 1, day);
    }
    const parsed = new Date(dateValue);
    return Number.isNaN(parsed.getTime()) ? null : parsed;
};

const isNewNotice = (createdAt) => {
    const createdDate = parseNoticeDate(createdAt);
    if (!createdDate) return false;
    const now = new Date();
    const diffDays = (now - createdDate) / (1000 * 60 * 60 * 24);
    return diffDays <= 3 && diffDays >= -1;
};

const isExpiredNotice = (validTill) => {
    const expiryDate = parseNoticeDate(validTill);
    if (!expiryDate) return false;
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    return expiryDate < today;
};

const NoticeCard = memo(({ item, onEdit, onDelete, showActions }) => {
    const [expanded, setExpanded] = useState(false);

    const displayDate = item.createdAt || item.updatedAt;
    const parsedCreatedAt = parseNoticeDate(displayDate);
    const parsedValidTill = parseNoticeDate(item.validTill);
    const expired = isExpiredNotice(item.validTill);

    const shortText = item.shortDescription || item.description || '';
    const fullText = item.description || item.shortDescription || '';
    const hasMoreText = fullText !== shortText && fullText.length > shortText.length;

    return (
        <View style={styles.card}>
            <View style={styles.titleRow}>
                <Icon name="campaign" size={22} color="#0B4DA2" />
                <Text style={styles.title}>{item.title}</Text>
                {expired && (
                    <View style={[styles.badge, { backgroundColor: '#6B7280' }]}>
                        <Text style={styles.badgeText}>EXPIRED</Text>
                    </View>
                )}
                {!expired && isNewNotice(displayDate) && (
                    <View style={styles.badge}>
                        <Text style={styles.badgeText}>NEW</Text>
                    </View>
                )}
            </View>

            <Text style={styles.content}>
                {expanded ? fullText : shortText}
            </Text>

            {parsedValidTill && (
                <Text style={[styles.date, { marginTop: 6 }]}>
                    Valid till: {parsedValidTill.toDateString()}
                </Text>
            )}

            <View style={styles.footer}>
                <View style={styles.dateRow}>
                    <Icon name="event" size={16} color="#777" />
                    <Text style={styles.date}>
                        {parsedCreatedAt ? parsedCreatedAt.toDateString() : 'No Date'}
                    </Text>
                </View>

                {(hasMoreText || fullText.length > 100) && (
                    <TouchableOpacity
                        onPress={() => setExpanded(prev => !prev)}
                        style={styles.readMoreRow}
                    >
                        <Text style={styles.readMore}>
                            {expanded ? 'Read Less' : 'Read More'}
                        </Text>
                        <Icon
                            name={expanded ? 'keyboard-arrow-up' : 'keyboard-arrow-down'}
                            size={22}
                            color="#0B4DA2"
                        />
                    </TouchableOpacity>
                )}
            </View>

            {showActions && (
                <View style={styles.actionRow}>
                    <TouchableOpacity
                        style={[styles.actionButton, styles.editButton]}
                        onPress={() => onEdit && onEdit(item)}
                    >
                        <Text style={styles.actionButtonText}>Edit</Text>
                    </TouchableOpacity>
                    <TouchableOpacity
                        style={[styles.actionButton, styles.deleteButton]}
                        onPress={() => onDelete && onDelete(item.id)}
                    >
                        <Text style={styles.actionButtonText}>Delete</Text>
                    </TouchableOpacity>
                </View>
            )}
        </View>
    );
});

const NoticeBoardScreen = ({ navigation, route }) => {
    const { user } = useContext(AuthContext);
    const schoolId = getEffectiveSchoolId(user);
    const source = route?.params?.source;
    const canManageNotices = user?.role === 'ROLE_ADMIN';
    const showActions = source === 'academic' && canManageNotices;

    const [notices, setNotices] = useState([]);
    const [loading, setLoading] = useState(true);
    const [refreshing, setRefreshing] = useState(false);
    const [errorMessage, setErrorMessage] = useState(null);

    const loadNotices = useCallback(async () => {
        const cacheKey = getStorageKey(schoolId, showActions);
        try {
            setErrorMessage(null);
            const data = showActions
                ? await getAllNotices(schoolId)
                : await getActiveNotices(schoolId);
            const list = Array.isArray(data) ? data : [];
            setNotices(list);
            await AsyncStorage.setItem(cacheKey, JSON.stringify(list));
        } catch (error) {
            console.log('Notice API failed, attempting cached load:', error?.message);
            const cached = await AsyncStorage.getItem(cacheKey);
            if (cached) {
                setNotices(JSON.parse(cached));
                setErrorMessage('Offline mode: showing cached notices.');
            } else {
                setNotices([]);
                setErrorMessage('Unable to load notices from server.');
            }
        } finally {
            setLoading(false);
            setRefreshing(false);
        }
    }, [schoolId, showActions]);

    useFocusEffect(
        useCallback(() => {
            loadNotices();
        }, [loadNotices])
    );

    const onRefresh = () => {
        setRefreshing(true);
        loadNotices();
    };

    const handleEdit = (notice) => {
        navigation &&
            navigation.navigate('EDIT_NOTICE', {
                noticeId: notice.id,
                notice,
            });
    };

    const handleDelete = (noticeId) => {
        Alert.alert(
            'Delete Notice',
            'Are you sure you want to delete this notice?',
            [
                {
                    text: 'Cancel',
                    style: 'cancel',
                },
                {
                    text: 'Delete',
                    onPress: async () => {
                        try {
                            await deleteNotice(schoolId, noticeId);
                            const updated = notices.filter(n => n.id !== noticeId);
                            setNotices(updated);
                            await AsyncStorage.setItem(
                                getStorageKey(schoolId, showActions),
                                JSON.stringify(updated)
                            );
                            Alert.alert('Success', 'Notice deleted successfully');
                        } catch (error) {
                            const msg =
                                error?.response?.data?.message ||
                                'Failed to delete notice';
                            Alert.alert('Error', msg);
                            console.error(error);
                        }
                    },
                    style: 'destructive',
                },
            ],
            { cancelable: false }
        );
    };

    if (loading) {
        return (
            <View style={styles.container}>
                <SubHeader title="Notice Board" />
                <View style={styles.loader}>
                    <ActivityIndicator size="large" color="#0B4DA2" />
                </View>
            </View>
        );
    }

    return (
        <View style={styles.container}>
            <SubHeader title="Notice Board" />

            {showActions && (
                <TouchableOpacity
                    style={styles.addButton}
                    onPress={() => navigation && navigation.navigate('ADD_NOTICE')}
                >
                    <Icon name="add" size={24} color="white" />
                    <Text style={styles.addButtonText}>Add Notice</Text>
                </TouchableOpacity>
            )}

            {errorMessage && (
                <View
                    style={{
                        backgroundColor: '#FFF3CD',
                        paddingHorizontal: 12,
                        paddingVertical: 8,
                        marginHorizontal: 12,
                        marginTop: 8,
                        borderRadius: 5,
                        flexDirection: 'row',
                        justifyContent: 'space-between',
                        alignItems: 'center',
                    }}
                >
                    <Text style={{ color: '#856404', fontSize: 12, flex: 1 }}>
                        {errorMessage}
                    </Text>
                    <TouchableOpacity onPress={onRefresh}>
                        <Text style={{ color: '#0A5ED7', fontWeight: '600', fontSize: 12 }}>
                            Retry
                        </Text>
                    </TouchableOpacity>
                </View>
            )}

            <FlatList
                data={notices}
                keyExtractor={(item) => item.id.toString()}
                renderItem={({ item }) => (
                    <NoticeCard
                        item={item}
                        onEdit={handleEdit}
                        onDelete={handleDelete}
                        showActions={showActions}
                    />
                )}
                contentContainerStyle={styles.list}
                removeClippedSubviews={true}
                initialNumToRender={10}
                maxToRenderPerBatch={10}
                windowSize={5}
                refreshControl={
                    <RefreshControl
                        refreshing={refreshing}
                        onRefresh={onRefresh}
                        colors={['#0B4DA2']}
                    />
                }
                ListEmptyComponent={
                    <View style={styles.emptyContainer}>
                        <Icon name="inbox" size={60} color="#ccc" />
                        <Text style={styles.emptyText}>No notices available</Text>
                    </View>
                }
            />
        </View>
    );
};

export default NoticeBoardScreen;
