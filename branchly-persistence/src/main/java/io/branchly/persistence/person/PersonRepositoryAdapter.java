package io.branchly.persistence.person;

import io.branchly.domain.person.Person;
import io.branchly.domain.person.PersonID;
import io.branchly.domain.tree.TreeID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * {@link io.branchly.domain.port.PersonRepository} backed by Spring Data JPA. Converts between domain and entity at the boundary.
 */
@Repository
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class PersonRepositoryAdapter implements io.branchly.domain.port.PersonRepository {

    /**
     * Spring Data repository for {@code person} rows.
     */
    private final PersonJpaRepository jpa;

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<Person> findById(PersonID personID) {
        return jpa.findById(personID.id()).map(PersonJpaEntity::toDomain);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Person> findByTree(TreeID treeID) {
        return jpa.findByTreeId(treeID.id()).stream()
                .map(PersonJpaEntity::toDomain)
                .toList();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Person save(Person person) {
        return jpa.save(PersonJpaEntity.fromDomain(person)).toDomain();
    }

    /**
     * {@inheritDoc}
     *
     * <p>The database's {@code ON DELETE CASCADE} removes the person's relationships.
     */
    @Override
    public void delete(PersonID personID) {
        jpa.deleteById(personID.id());
    }

}
