import { Routes, Route, Link } from "react-router-dom";
import AvailabilityPage from "./pages/AvailabilityPage";

function Home() {
    return (
        <div>
            <h1>Home</h1>
            <Link to="/availability">Go to Availability</Link>
        </div>
    );
}

export default function App() {
    return (
        <Routes>
            <Route path="/" element={<Home />} />
            <Route path="/availability" element={<AvailabilityPage />} />
        </Routes>
    );
}
