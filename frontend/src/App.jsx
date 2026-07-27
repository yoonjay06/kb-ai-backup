// src/App.jsx
import { BrowserRouter, Routes, Route } from 'react-router-dom';
import Layout from './components/Layout/Layout';
import MainHome from './pages/MainHome';
import InputForm from './pages/InputForm';
import Dashboard from './pages/Dashboard';
import ProductDetail from './pages/ProductDetail';
import ProductsOverview from './pages/ProductsOverview';
import TradeMonitor from './pages/TradeMonitor';
import AuthPage from './pages/AuthPage';
import AlertInbox from './pages/AlertInbox';
import ProfileChecklist from './pages/ProfileChecklist';

function App() {
    return (
        <BrowserRouter>
            <Routes>
                <Route element={<Layout />}>
                    <Route path="/" element={<MainHome />} />
                    <Route path="/new" element={<InputForm />} />
                    <Route path="/dashboard" element={<Dashboard />} />
                    <Route path="/trades" element={<TradeMonitor />} />
                    <Route path="/alerts" element={<AlertInbox />} />
                    <Route path="/profile/checklist" element={<ProfileChecklist />} />
                    <Route path="/products" element={<ProductsOverview />} />
                    <Route path="/product/:id" element={<ProductDetail />} />
                    <Route path="/login" element={<AuthPage mode="login" />} />
                    <Route path="/register" element={<AuthPage mode="register" />} />
                </Route>
            </Routes>
        </BrowserRouter>
    );
}

export default App;
