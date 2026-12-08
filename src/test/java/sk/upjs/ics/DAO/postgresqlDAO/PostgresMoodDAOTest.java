package sk.upjs.ics.DAO.postgresqlDAO;

import org.junit.jupiter.api.Test;
import sk.upjs.ics.Factory;
import sk.upjs.ics.DAO.*;
import sk.upjs.ics.model.*;
import static org.junit.jupiter.api.Assertions.*;

class PostgresMoodDAOTest extends DaoTestBase {
    private final MoodDAO dao = Factory.INSTANCE.getMoodDAO();
    @Test
    void testFindAll() {
        assertFalse(dao.findAll().isEmpty());
        assertTrue(dao.findAll().stream().anyMatch(x -> x.getName().equals("Happy")));
    }

    @Test
    void testFindByNameAndId() {
        Mood value = dao.findByName("happy");
        assertNotNull(value);
        assertEquals("Happy", value.getName());
        assertEquals(value.getName(), dao.findById(value.getId()).getName());
        assertNull(dao.findById(-1));
        assertNull(dao.findByName(uniqueName()));
    }
}
