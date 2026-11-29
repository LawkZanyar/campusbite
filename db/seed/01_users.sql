-- M1/M2 (owner: Lawk) - one demo user per role. Password for all three: Pass123!
-- The long text is the BCrypt hash of "Pass123!" (made with BCryptPasswordEncoder.encode).
-- Insert order matters: student = id 1, kitchen = id 2, admin = id 3.
INSERT INTO users (full_name, email, password_hash, role, active) VALUES
  ('Demo Student', 'student@campusbite.test', '$2a$10$o4SrnG1Z5jbku5P7.oyhte6JxEr7E1sxqtdLOnzZHDboi4IltdixS', 'STUDENT', TRUE),
  ('Demo Kitchen', 'kitchen@campusbite.test', '$2a$10$o4SrnG1Z5jbku5P7.oyhte6JxEr7E1sxqtdLOnzZHDboi4IltdixS', 'KITCHEN', TRUE),
  ('Demo Admin',   'admin@campusbite.test',   '$2a$10$o4SrnG1Z5jbku5P7.oyhte6JxEr7E1sxqtdLOnzZHDboi4IltdixS', 'ADMIN',   TRUE);
