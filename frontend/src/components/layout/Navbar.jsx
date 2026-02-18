import React from 'react';
import { LogOut, User, Bell } from 'lucide-react';
import authService from '../../api/authService';
import { useNavigate } from 'react-router-dom';

const Navbar = () => {
  const navigate = useNavigate();
  const user = JSON.parse(localStorage.getItem('user') || '{}');

  const handleLogout = () => {
    authService.logout();
    navigate('/login');
  };

  return (
    <nav className="bg-white border-b border-gray-200 px-6 py-3 flex justify-between items-center sticky top-0 z-50">
      <div className="flex items-center gap-2">
        <div className="w-8 h-8 bg-blue-600 rounded-lg flex items-center justify-center text-white font-bold">A</div>
        <span className="font-bold text-xl tracking-tight">Aura Admin</span>
      </div>

      <div className="flex items-center gap-6">
        <button className="text-gray-500 hover:text-blue-600 transition-colors">
          <Bell className="h-5 w-5" />
        </button>
        
        <div className="flex items-center gap-3 border-l pl-6 border-gray-100">
          <div className="text-right">
            <p className="text-sm font-semibold text-gray-900">{user.name || 'Admin User'}</p>
            <p className="text-xs text-gray-500 capitalize">{user.role || 'Super Admin'}</p>
          </div>
          <button 
            onClick={handleLogout}
            className="p-2 bg-gray-50 text-gray-600 rounded-full hover:bg-red-50 hover:text-red-600 transition-all"
          >
            <LogOut className="h-5 w-5" />
          </button>
        </div>
      </div>
    </nav>
  );
};

export default Navbar;