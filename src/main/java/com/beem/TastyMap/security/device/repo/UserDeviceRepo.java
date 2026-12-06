package com.beem.TastyMap.security.device.repo;

import com.beem.TastyMap.security.device.entity.UserDeviceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface UserDeviceRepo extends JpaRepository<UserDeviceEntity,Long> {
    @Modifying
    @Query("UPDATE UserDeviceEntity d SET d.fcmToken = null WHERE d.fcmToken = :token")
    void clearFcmToken(@Param("token") String token);

    Optional<UserDeviceEntity>findByUser_IdAndDeviceId(Long userId, String deviceId);

    @Query("SELECT d.notificationsEnabled FROM UserDeviceEntity d WHERE d.user.id = :userId AND d.deviceId = :deviceId")
    Optional<Boolean> findNotificationPreference(@Param("userId") Long userId, @Param("deviceId") String deviceId);

    @Query("SELECT d.fcmToken FROM UserDeviceEntity d WHERE d.user.id = :userId AND d.fcmToken IS NOT NULL AND d.notificationsEnabled = true")
    List<String> findActiveAndEnabledFcmTokensByUserId(@Param("userId") Long userId);

    boolean existsByUser_IdAndLastCityIgnoreCase(Long userId, String lastCity);

    @Query("SELECT COUNT(d) > 0 FROM UserDeviceEntity d WHERE d.user.id = :userId AND d.lastIpAddress LIKE :subnetPattern")
    boolean existsByUser_IdAndSubnet(@Param("userId") Long userId, @Param("subnetPattern") String subnetPattern);

    boolean existsByUser_Id(Long userId);

    @Modifying
    @Query("UPDATE UserDeviceEntity d SET d.fcmToken = NULL WHERE d.fcmToken = :fcmToken AND (d.user.id <> :userId OR d.deviceId <> :deviceId)")
    void nullifyTokenFromOtherDevices(@Param("fcmToken") String fcmToken, @Param("userId") Long userId, @Param("deviceId") String deviceId);
}
