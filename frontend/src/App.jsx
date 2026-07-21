// src/App.jsx
import { BrowserRouter, Routes, Route } from 'react-router-dom';
import Layout from './components/Layout/Layout';
import InputForm from './pages/InputForm';
import Dashboard from './pages/Dashboard';
import ProductDetail from './pages/ProductDetail';
import ProductsOverview from './pages/ProductsOverview';

function App() {
    return (
        <BrowserRouter>
            <Routes>
                <Route element={<Layout />}>
                    <Route path="/" element={<InputForm />} />
                    <Route path="/dashboard" element={<Dashboard />} />
                    <Route path="/products" element={<ProductsOverview />} />
                    <Route path="/product/:id" element={<ProductDetail />} />
                </Route>
            </Routes>
        </BrowserRouter>
    );
}

export default App;