import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class MainFrame extends JFrame implements ActionListener {

    private final JButton viewButton;
    private final JButton insertButton;
    private final JButton deleteButton;
    private final ViewFrame viewFrame;
    private final InsertFrame insertFrame;
    private final DeleteFrame deleteFrame;
    private final DatabaseConnector dbConnector;

    public MainFrame(User user) {
        super("Main Frame");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(400, 200);
        setLayout(new FlowLayout());

        dbConnector = new DatabaseConnector();
        viewFrame = new ViewFrame("View Data", dbConnector, user);
        insertFrame = new InsertFrame("Insert Data", dbConnector);
        deleteFrame = new DeleteFrame("Delete Data", dbConnector, user);

        viewButton = new JButton("View Data");
        insertButton = new JButton("Insert Data");
        deleteButton = new JButton("Delete Data");

        viewButton.addActionListener(this);
        insertButton.addActionListener(this);
        deleteButton.addActionListener(this);

        add(viewButton);
        add(insertButton);
        add(deleteButton);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                dbConnector.closeConnection();
            }
        });

        setVisible(true);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == viewButton) {
            viewFrame.setVisible(true);
            insertFrame.setVisible(false);
            deleteFrame.setVisible(false);
        } else if (e.getSource() == insertButton) {
            insertFrame.setVisible(true);
            viewFrame.setVisible(false);
            deleteFrame.setVisible(false);
        } else if (e.getSource() == deleteButton) {
            deleteFrame.setVisible(true);
            viewFrame.setVisible(false);
            insertFrame.setVisible(false);
        }
    }

    public static void main(String[] args) {
        User user = new User("RestrictedUser", true, true, true, true);
        SwingUtilities.invokeLater(() -> new MainFrame(user));
    }
}
