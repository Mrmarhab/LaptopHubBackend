package com.laptophub.laptophub_backend.address.repository;

import com.laptophub.laptophub_backend.address.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface AddressRepository extends JpaRepository<Address,UUID> {
 List<Address> findByUserAccountIdOrderByDefaultAddressDescCreatedAtAscIdAsc(UUID userAccountId);
 Optional<Address> findByIdAndUserAccountId(UUID id,UUID userAccountId);
 long countByUserAccountId(UUID userAccountId);
 Optional<Address> findByUserAccountIdAndDefaultAddressTrue(UUID userAccountId);
 Optional<Address> findFirstByUserAccountIdOrderByCreatedAtAscIdAsc(UUID userAccountId);
}
