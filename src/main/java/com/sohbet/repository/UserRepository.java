
package com.sohbet.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.sohbet.domain.User;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

	// Email ile kullanıcı bulur ve rollerini de yükler.
	@EntityGraph(attributePaths = "roles")
	Optional<User> findByEmail(String email);

	boolean existsByEmail(String email);

	// Sayfalı kullanıcı listesi.
	@Override
	@EntityGraph(attributePaths = "roles")
	Page<User> findAll(Pageable pageable);

	// Kullanıcının profil fotoğrafına göre kullanıcıları bulur.
	@Query("SELECT u FROM User u JOIN u.profileImage i WHERE i.id = :imageId")
	List<User> findUserByImageId(@Param("imageId") String imageId);

	// Profil fotoğrafını kullanan kullanıcı sayısı.
	@Query("SELECT COUNT(u) FROM User u JOIN u.profileImage i WHERE i.id = :imageId")
	Long findUserCountByImageId(@Param("imageId") String imageId);

	// ID ile kullanıcı bulur ve profil fotoğrafını yükler.
	@Query("SELECT u FROM User u WHERE u.id = :id")
	@EntityGraph(attributePaths = { "profileImage", "roles" })
	Optional<User> findUserById(@Param("id") Long id);

	// İsme göre kullanıcı arar.
	@Query("""
			    SELECT u FROM User u
			    WHERE LOWER(u.firstName) LIKE LOWER(CONCAT('%', :firstName, '%'))
			""")
	List<User> searchUsersByUserName(@Param("firstName") String firstName);

	@Query("""
			    SELECT DISTINCT u
			    FROM User u
			    LEFT JOIN FETCH u.friends
			    WHERE u.id = :userId
			""")
	Optional<User> findUserWithFriends(@Param("userId") Long userId);

	@Query("""
    	    SELECT COUNT(DISTINCT u)
    	    FROM User u
    	    LEFT JOIN u.myImages i
    	    WHERE i.id = :imageId
    	       OR u.profileImage.id = :imageId
    	""")
    	long countUsersUsingImage(@Param("imageId") String imageId);
}
