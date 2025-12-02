import javax.swing.*;
import java.awt.*;

public class LoginWindow extends JFrame {
    public LoginWindow() {
        setTitle("Library Management System - Login");
        setSize(420, 280);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(12, 12));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JLabel title = new JLabel("Library Management System");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        top.add(title);

        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        form.add(new JLabel("Email:"));
        JTextField email = new JTextField();
        form.add(email);

        form.add(new JLabel("Password:"));
        JPasswordField pass = new JPasswordField();
        form.add(pass);

        JButton login = new JButton("Login");
        login.addActionListener(e -> {
            String mail = email.getText().trim();
            String pwd = new String(pass.getPassword());
            User u = Database.findUser(mail);
            if (u != null && u.verifyPassword(pwd)) {
                dispose();
                new DashboardWindow(u);
            } else {
                JOptionPane.showMessageDialog(this, "Invalid email or password.", "Login Failed", JOptionPane.ERROR_MESSAGE);
            }
        });

        JButton reg = new JButton("Register");
        reg.addActionListener(e -> new RegisterWindow());

        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.add(reg);
        south.add(login);

        add(top, BorderLayout.NORTH);
        add(form, BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);

        setVisible(true);
    }
}
