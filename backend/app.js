const express = require('express');
const bodyParser = require('body-parser');
const db = require('./db');

const app = express();
app.use(bodyParser.json());

// Get all tasks
app.get('/tasks', (req, res) => {
  db.query('SELECT * FROM tasks', (err, results) => {
    if (err) throw err;
    res.json(results);
  });
});

// Add a new task
app.post('/tasks', (req, res) => {
  const { title } = req.body;
  db.query('INSERT INTO tasks (title) VALUES (?)', [title], (err, result) => {
    if (err) throw err;
    res.json({ message: 'Task added!', id: result.insertId });
  });
});

// Update task (mark completed)
app.put('/tasks/:id', (req, res) => {
  const { id } = req.params;
  db.query('UPDATE tasks SET completed = TRUE WHERE id = ?', [id], (err) => {
    if (err) throw err;
    res.json({ message: 'Task completed!' });
  });
});

// Delete a task
app.delete('/tasks/:id', (req, res) => {
  const { id } = req.params;
  db.query('DELETE FROM tasks WHERE id = ?', [id], (err) => {
    if (err) throw err;
    res.json({ message: 'Task deleted!' });
  });
});

app.listen(3000, () => {
  console.log('Server running on http://localhost:3000');
});
