import { Routes, Route, Link } from "react-router-dom";
import SchedulePage from "./pages/Driver/SchedulePage";
import RidesPage from "./pages/Driver/RidesPage";
import RequestRidePage from "./pages/Rider/RequestRidePage";

function Home() {
    return (
        <div>
            <h1>Home</h1>
            <Link to="/rider/request-ride">Go to Rider view</Link>
            <br />
            <Link to="/driver/rides">Go to Driver view</Link>
        </div>
    );
}

export default function App() {
    return (
        <Routes>
            <Route path="/" element={<Home />} />
            <Route path="/rider/request-ride" element={<RequestRidePage />} />
            <Route path="/driver/schedule" element={<SchedulePage />} />
            <Route path="/driver/rides" element={<RidesPage />} />
            
        </Routes>
    );
}
