import jakarta.servlet.http.HttpServletResponse;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;


public class DB {
    /**
     * Returns a connection object to DB. This can only be accessed through a servlet.
     * Neither error should be thrown if DB is up and you do everything right
     * @param username username under which to connect
     * @return connection to DB
     * @throws SQLException if the connection to DB fails
     * @throws NamingException if the username is invalid
     */
    private static Connection connect(String username) throws SQLException, NamingException {
        Context ctx = new InitialContext();
        DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/" + username);
        return ds.getConnection();
    }

    /**
     * Returns a connection object to DB under a user with full access to users and profiles tables.
     * This user is intended for situations where a user's private data is going to be modified. Before
     * reading or altering the table under this connection, make sure that the user is authenticated.
     * This DB user is powerful, users accounts are at risk. This can only be accessed through a servlet.
     * Neither error should be thrown if DB is up and you do everything right
     * @return connection to DB
     * @throws SQLException if the connection to DB fails
     * @throws NamingException if the username is invalid
     */
    public static Connection connectPrivate() throws SQLException, NamingException {
        return connect("loginDB");
    }

    /**
     * Returns a connection object to DB under a user with full access to post tables and read access to profiles.
     * This user is intended for situations where public data (like posts) is uploaded or accessed.
     * This DB user has full power over everything dealing with posts, so again, be careful.
     * This can only be accessed through a servlet.
     * Neither error should be thrown if DB is up and you do everything right
     * @return connection to DB
     * @throws SQLException if the connection to DB fails
     * @throws NamingException if the username is invalid
     */
    public static Connection connectPublic() throws SQLException, NamingException {
        return connect("clubhub");
    }
}
