package com.household.auth;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface OtpRepository extends JpaRepository<OtpRecord,Long>{
 List<OtpRecord> findTop5ByEmailAndConsumedFalseOrderByIdDesc(String email);
}
