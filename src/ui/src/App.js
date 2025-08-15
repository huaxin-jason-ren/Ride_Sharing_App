// import React ,{useState}from 'react';

// function App() {
//   const[count,setCount]=useState(0);

//   return(
//     <>
//     <p>
//       Current count is :
//       {' '}
//       {count}
//     </p>
//     <button 
//       type="button"
//       onClick={()=> setCount(count+1)}
//     >
//       Increment Count
//     </button>
//     </>
//   );

  
// }

// export default App;

import React,{useState} from 'react';

const API_BASE_URL = process.env.REACT_APP_API_BASE_URL;

function App(){
  const[data, setData]= useState(null);
  const[loading, setLoading]= useState(false);

  const fetchData = async()=>{
    setLoading(true);
    setData(null);
    try{
      const res=await fetch(
        `${API_BASE_URL}/test`,
      );
      if(res.status > 299){
        setData(`woops! bad response status ${res.status} from API`);
        return;
      }
      setData(await res.text());
    }catch(e){
      setData(`woops! an error occured: ${e}`);
    }finally{
      setLoading(false);
    }

  };

  return(
    <>
      {data && <p>{data}</p>}
      {loading && <p>loading...</p>}
      <button
        disabled={loading}
        type="button"
        onClick={fetchData}
      >
        Fetch Data
      </button>
    </>
  );
}

export default App;