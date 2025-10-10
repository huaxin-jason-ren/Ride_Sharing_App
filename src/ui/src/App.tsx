import { Routes, Route, Navigate } from "react-router-dom";
import SchedulePage from "./pages/Driver/SchedulePage";
import RidesPage from "./pages/Driver/RidesPage";
import RequestRidePage from "./pages/Rider/RequestRidePage";
import RegisterPage from "./pages/RegisterPage";
import LoginPage from "./pages/LoginPage";
import HomePage from "./pages/HomePage";
import WalletPage from "./pages/Wallet";
import { getSession, isAuthenticated } from "./Auth";

function ProtectedRoute({ children, requiredRole }: { children: React.ReactNode; requiredRole: string }) {
    if (!isAuthenticated()) {
        return <Navigate to="/" replace />;
    }
    
    const session = getSession();
    if (!session || session.role !== requiredRole) {
        return <Navigate to="/" replace />;
    }
    
    return <>{children}</>;
}

export default function App() {
    return (
        <Routes>
            <Route path="/" element={<HomePage />} />
            <Route path="/register" element={<RegisterPage />} />
            <Route path="/login" element={<LoginPage />} />

            <Route path="/rider/request-ride" element={
                <ProtectedRoute requiredRole="RIDER">
                    <RequestRidePage />
                </ProtectedRoute>
            } />
            <Route path="/driver/schedule" element={
                <ProtectedRoute requiredRole="DRIVER">
                    <SchedulePage />
                </ProtectedRoute>
            } />
            <Route path="/driver/rides" element={
                <ProtectedRoute requiredRole="DRIVER">
                    <RidesPage />
                </ProtectedRoute>
            } />
            <Route path="/wallet" element={
                <ProtectedRoute requiredRole="RIDER">
                    <WalletPage />
                </ProtectedRoute>
            } />
            <Route path="/driver/wallet" element={
                <ProtectedRoute requiredRole="DRIVER">
                    <WalletPage />
                </ProtectedRoute>
            } />
        </Routes>
    );
}
