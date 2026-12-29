package com.fittrack.repository;

import com.fittrack.model.UserDataRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserDataRecordRepository extends JpaRepository<UserDataRecord, Long> {
    List<UserDataRecord> findAllByOwnerEmailAndDataTypeOrderByIdAsc(String ownerEmail, String dataType);
    List<UserDataRecord> findAllByOwnerEmailAndDataTypeOrderByIdDesc(String ownerEmail, String dataType);
    List<UserDataRecord> findAllByDataTypeOrderByIdAsc(String dataType);
    Optional<UserDataRecord> findByOwnerEmailAndDataTypeAndRecordKey(String ownerEmail, String dataType, String recordKey);
    long deleteByOwnerEmailAndDataTypeAndRecordKey(String ownerEmail, String dataType, String recordKey);
    long deleteAllByOwnerEmailAndDataType(String ownerEmail, String dataType);
    long deleteAllByOwnerEmailAndDataTypeIn(String ownerEmail, Collection<String> dataTypes);
}
