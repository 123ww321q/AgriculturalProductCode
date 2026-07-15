package edu.tianshang.agriculturalproductcode.repository;

import edu.tianshang.agriculturalproductcode.entity.SysUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<SysUser, Long> {
    Optional<SysUser> findByUsername(String username);
    // 自动继承 findAll, deleteById 等管理方法
}