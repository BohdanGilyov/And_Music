package sk.upjs.ics.DAO.postgresqlDAO;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.Factory;
import sk.upjs.ics.DAO.*;
import sk.upjs.ics.model.*;
import static org.junit.jupiter.api.Assertions.*;

class PostgresGenreDAOTest extends DaoTestBase {
    private final GenreDAO dao = Factory.INSTANCE.getGenreDAO();
    @Test
    void testFindAll() {
        assertFalse(dao.findAll().isEmpty());
        assertTrue(dao.findAll().stream().anyMatch(x -> x.getName().equals("Rock")));
    }

    @Test
    void testFindByNameAndId() {
        Genre value = dao.findByName("rock");
        assertNotNull(value);
        assertEquals("Rock", value.getName());
        assertEquals(value.getName(), dao.findById(value.getId()).getName());
        assertNull(dao.findById(-1));
        assertNull(dao.findByName(uniqueName()));
    }
}
