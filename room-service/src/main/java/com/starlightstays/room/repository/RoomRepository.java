package com.starlightstays.room.repository;

import com.starlightstays.room.entity.Room;
import com.starlightstays.room.entity.RoomStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long>, JpaSpecificationExecutor<Room> {
    List<Room> findByPropertyId(Long propertyId);
    List<Room> findByPropertyIdAndStatus(Long propertyId, RoomStatus status);
    boolean existsByPropertyIdAndRoomNumber(Long propertyId, String roomNumber);
}
