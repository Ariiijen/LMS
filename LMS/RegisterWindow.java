import javax.swing.*;
import java.awt.*;

public class RegisterWindow extends JFrame {
    public RegisterWindow() {
        setTitle("Register");
        setSize(420, 300);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(12, 12));

        JPanel form = new JPanel(new GridLayout(4, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        form.add(new JLabel("Name:"));
        JTextField name = new JTextField();
        form.add(name);

        form.add(new JLabel("Email:"));
        JTextField email = new JTextField();
        form.add(email);

        form.add(new JLabel("Password:"));
        JPasswordField pass = new JPasswordField();
        form.add(pass);

        form.add(new JLabel("Confirm:"));
        JPasswordField pass2 = new JPasswordField();
        form.add(pass2);

        JButton create = new JButton("Create Account");
        create.addActionListener(e -> {
            String n = name.getText().trim();
            String em = email.getText().trim();
            String p = new String(pass.getPassword());
            String p2 = new String(pass2.getPassword());
            if (n.isEmpty() || em.isEmpty() || p.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Fill all fields.");
                return;
            }
            if (!p.equals(p2)) {
                JOptionPane.showMessageDialog(this, "Passwords don't match.");
                return;
            }
            String id = "U" + (Database.getUsers().size() + 1);
            Database.addUser(new User(id, n, em, HashUtils.hashPassword(p)));
            JOptionPane.showMessageDialog(this, "Account created! Login now.");
            dispose();
        });

        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.add(create);

        add(form, BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);

        setVisible(true);
    }
}
