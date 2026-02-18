import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import Login from './pages/Login';

function App() {
  return (
    <Router>
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="/" element={<Navigate to="/login" />} />
        {/* We will add the Dashboard route here in the next step */}
        <Route path="/dashboard" element={<div className="p-10 text-2xl">Dashboard (Coming Soon)</div>} />
      </Routes>
    </Router>
  );
}

export default App;